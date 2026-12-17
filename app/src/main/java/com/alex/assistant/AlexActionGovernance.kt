package com.alex.assistant

/**
 * Local safety gate for Alex actions.
 *
 * This class decides whether an action may be offered for execution.
 * It does not execute network, device, or account actions itself.
 */
enum class AlexActionClass {
    READ_ONLY,
    REVERSIBLE_LOCAL,
    EXTERNAL_WRITE,
    SENSITIVE,
    IRREVERSIBLE
}

enum class AlexAuthProof {
    NONE,
    VOICE_MATCH,
    DEVICE_BIOMETRIC_OR_CREDENTIAL
}

enum class AlexApproval {
    NOT_REQUIRED,
    PENDING,
    APPROVED,
    REJECTED
}

enum class AlexGateResult {
    ALLOW_AUTONOMOUS,
    REQUIRE_EXPLICIT_APPROVAL,
    REQUIRE_DEVICE_AUTH_AND_APPROVAL,
    BLOCK_EMERGENCY_STOP,
    BLOCK_NOT_ALLOWLISTED,
    BLOCK_INVALID_APPROVAL
}

data class AlexActionRequest(
    val actionId: String,
    val actionClass: AlexActionClass,
    val isAllowlisted: Boolean,
    val emergencyStopActive: Boolean,
    val userEnabledAutonomy: Boolean,
    val approval: AlexApproval = AlexApproval.PENDING,
    val authProof: AlexAuthProof = AlexAuthProof.NONE
)

object AlexActionGovernance {
    /**
     * Voice matching is intentionally never accepted as proof for sensitive actions.
     * External writes and irreversible actions always require explicit approval.
     */
    fun evaluate(request: AlexActionRequest): AlexGateResult {
        if (request.emergencyStopActive) return AlexGateResult.BLOCK_EMERGENCY_STOP
        if (!request.isAllowlisted || request.actionId.isBlank()) {
            return AlexGateResult.BLOCK_NOT_ALLOWLISTED
        }

        val needsDeviceAuth = request.actionClass == AlexActionClass.SENSITIVE ||
            request.actionClass == AlexActionClass.IRREVERSIBLE
        val needsApproval = request.actionClass == AlexActionClass.EXTERNAL_WRITE ||
            needsDeviceAuth

        if (needsDeviceAuth &&
            request.authProof != AlexAuthProof.DEVICE_BIOMETRIC_OR_CREDENTIAL
        ) {
            return AlexGateResult.REQUIRE_DEVICE_AUTH_AND_APPROVAL
        }

        if (needsApproval && request.approval != AlexApproval.APPROVED) {
            return AlexGateResult.REQUIRE_EXPLICIT_APPROVAL
        }

        if (request.approval == AlexApproval.REJECTED) {
            return AlexGateResult.BLOCK_INVALID_APPROVAL
        }

        return when (request.actionClass) {
            AlexActionClass.READ_ONLY,
            AlexActionClass.REVERSIBLE_LOCAL -> {
                if (request.userEnabledAutonomy) AlexGateResult.ALLOW_AUTONOMOUS
                else AlexGateResult.REQUIRE_EXPLICIT_APPROVAL
            }
            AlexActionClass.EXTERNAL_WRITE,
            AlexActionClass.SENSITIVE,
            AlexActionClass.IRREVERSIBLE -> AlexGateResult.ALLOW_AUTONOMOUS
        }
    }
}
