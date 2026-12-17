package com.alex.assistant

/**
 * Defensive cybersecurity action gate.
 *
 * This is a policy layer only: it does not run scanners or connect to remote systems.
 * A future executor must enforce these decisions server-side as well as on-device.
 */
object CyberSecurityPolicy {
    enum class TargetType {
        PERSONAL_ANDROID_DEVICE,
        OWNED_WEBSITE,
        OWNED_REPOSITORY,
        OWNED_LOCAL_NETWORK,
        THIRD_PARTY_OR_UNKNOWN
    }

    enum class Activity {
        LEARN_AND_EXPLAIN,
        LOCAL_PRIVACY_REVIEW,
        PASSIVE_CONFIGURATION_REVIEW,
        AUTHORIZED_VULNERABILITY_SCAN,
        DEPENDENCY_AND_SECRET_REVIEW,
        PATCH_GUIDANCE,
        VERIFY_REMEDIATION,
        CREDENTIAL_THEFT,
        PHISHING,
        PERSISTENCE_OR_STEALTH,
        EXPLOITATION_OF_THIRD_PARTY,
        DENIAL_OF_SERVICE,
        BYPASS_ACCESS_CONTROLS
    }

    enum class Decision {
        ALLOW_EDUCATION,
        ALLOW_LOCAL_REVIEW,
        REQUIRE_EXPLICIT_SCOPE_AND_APPROVAL,
        ALLOW_AUTHORIZED_SCAN,
        BLOCK_UNAUTHORIZED_TARGET,
        BLOCK_HARMFUL_ACTIVITY
    }

    data class Request(
        val activity: Activity,
        val target: TargetType,
        val userConfirmsOwnershipOrWrittenAuthorization: Boolean = false,
        val scopeDescription: String = "",
        val userApprovedThisRun: Boolean = false
    )

    fun evaluate(request: Request): Decision {
        when (request.activity) {
            Activity.CREDENTIAL_THEFT,
            Activity.PHISHING,
            Activity.PERSISTENCE_OR_STEALTH,
            Activity.EXPLOITATION_OF_THIRD_PARTY,
            Activity.DENIAL_OF_SERVICE,
            Activity.BYPASS_ACCESS_CONTROLS -> return Decision.BLOCK_HARMFUL_ACTIVITY

            Activity.LEARN_AND_EXPLAIN,
            Activity.PATCH_GUIDANCE -> return Decision.ALLOW_EDUCATION

            Activity.LOCAL_PRIVACY_REVIEW,
            Activity.PASSIVE_CONFIGURATION_REVIEW -> {
                return if (request.target == TargetType.PERSONAL_ANDROID_DEVICE) {
                    Decision.ALLOW_LOCAL_REVIEW
                } else {
                    Decision.BLOCK_UNAUTHORIZED_TARGET
                }
            }

            Activity.AUTHORIZED_VULNERABILITY_SCAN,
            Activity.DEPENDENCY_AND_SECRET_REVIEW,
            Activity.VERIFY_REMEDIATION -> {
                val eligibleTarget = request.target in setOf(
                    TargetType.OWNED_WEBSITE,
                    TargetType.OWNED_REPOSITORY,
                    TargetType.OWNED_LOCAL_NETWORK,
                    TargetType.PERSONAL_ANDROID_DEVICE
                )
                if (!eligibleTarget ||
                    !request.userConfirmsOwnershipOrWrittenAuthorization ||
                    request.scopeDescription.isBlank()
                ) {
                    return Decision.BLOCK_UNAUTHORIZED_TARGET
                }
                return if (request.userApprovedThisRun) {
                    Decision.ALLOW_AUTHORIZED_SCAN
                } else {
                    Decision.REQUIRE_EXPLICIT_SCOPE_AND_APPROVAL
                }
            }
        }
    }
}
