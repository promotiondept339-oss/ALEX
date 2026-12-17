package com.alex.assistant

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Safe planning layer for Alex calling.
 *
 * This module estimates costs and chooses an offered route. It does NOT place calls.
 * Provider rates are configurable snapshots and must be refreshed/verified before use.
 */
enum class AlexCallDestination { APP_CONTACT, BANGLADESH_MOBILE, BANGLADESH_LANDLINE, INTERNATIONAL }
enum class AlexCallRoute { FREE_APP_TO_APP, ALAAP_CLOUD, LINK3_IPTSP, NO_VERIFIED_ROUTE }
enum class AlexProviderStatus { NOT_CONNECTED, CONNECTED, VERIFICATION_REQUIRED, UNAVAILABLE }

data class AlexCallProvider(
    val route: AlexCallRoute,
    val status: AlexProviderStatus,
    val domesticPerMinuteBdt: BigDecimal?,
    val monthlyFeeBdt: BigDecimal = BigDecimal.ZERO,
    val includedDomesticMinutes: Int = 0,
    val freePeerCalling: Boolean = false,
    val tariffVerified: Boolean = false,
    val tariffNote: String = ""
)

data class AlexCallRequest(
    val destination: AlexCallDestination,
    val bothContactsSupportSameFreeApp: Boolean = false,
    val estimatedMinutes: Int = 1,
    val monthlyMinutesAlreadyUsed: Int = 0,
    val userApprovedPaidCall: Boolean = false
)

data class AlexCallEstimate(
    val route: AlexCallRoute,
    val estimatedChargeBdt: BigDecimal?,
    val requiresPaidCallApproval: Boolean,
    val available: Boolean,
    val explanation: String
)

object AlexCallingPlanner {
    private val alaapCloud = AlexCallProvider(
        route = AlexCallRoute.ALAAP_CLOUD,
        status = AlexProviderStatus.NOT_CONNECTED,
        domesticPerMinuteBdt = BigDecimal("0.35"),
        monthlyFeeBdt = BigDecimal("100.00"),
        includedDomesticMinutes = 250,
        tariffVerified = false,
        tariffNote = "Published plan snapshot: BDT 100/month, 250 domestic minutes, then BDT 0.35/min; VAT applies. Reconfirm before activation."
    )

    private val link3 = AlexCallProvider(
        route = AlexCallRoute.LINK3_IPTSP,
        status = AlexProviderStatus.NOT_CONNECTED,
        domesticPerMinuteBdt = BigDecimal("0.35"),
        monthlyFeeBdt = BigDecimal.ZERO,
        includedDomesticMinutes = 0,
        freePeerCalling = true,
        tariffVerified = false,
        tariffNote = "Indicative midpoint of published BDT 0.30–0.40/min range; VAT and plan/line charges may apply. Confirm current tariff with provider."
    )

    fun estimate(request: AlexCallRequest): AlexCallEstimate {
        if (request.estimatedMinutes <= 0 || request.monthlyMinutesAlreadyUsed < 0) {
            return AlexCallEstimate(
                AlexCallRoute.NO_VERIFIED_ROUTE, null, false, false,
                "Call duration or usage value is invalid."
            )
        }

        if (request.destination == AlexCallDestination.APP_CONTACT &&
            request.bothContactsSupportSameFreeApp
        ) {
            return AlexCallEstimate(
                AlexCallRoute.FREE_APP_TO_APP, BigDecimal.ZERO, false, true,
                "Internet app-to-app route may be free. Both parties need the same supported app and internet access."
            )
        }

        if (request.destination == AlexCallDestination.INTERNATIONAL) {
            return AlexCallEstimate(
                AlexCallRoute.NO_VERIFIED_ROUTE, null, false, false,
                "No international route is enabled. Check provider coverage and rates separately."
            )
        }

        val minutes = request.estimatedMinutes
        val used = request.monthlyMinutesAlreadyUsed
        val alaapIncludedLeft = (alaapCloud.includedDomesticMinutes - used).coerceAtLeast(0)
        val alaapChargeableMinutes = (minutes - alaapIncludedLeft).coerceAtLeast(0)
        val alaapEstimate = alaapCloud.monthlyFeeBdt.add(
            alaapCloud.domesticPerMinuteBdt!!.multiply(BigDecimal(alaapChargeableMinutes))
        )

        val linkEstimate = link3.domesticPerMinuteBdt!!.multiply(BigDecimal(minutes))
        val best = if (alaapEstimate <= linkEstimate) {
            AlexCallEstimate(
                alaapCloud.route, alaapEstimate.setScale(2, RoundingMode.HALF_UP),
                true, false,
                "Alaap Cloud is a planning estimate only. Provider account is not connected; monthly fee and VAT may apply."
            )
        } else {
            AlexCallEstimate(
                link3.route, linkEstimate.setScale(2, RoundingMode.HALF_UP),
                true, false,
                "Link3 is a planning estimate only. Provider account is not connected; VAT and any line charges may apply."
            )
        }

        return if (request.userApprovedPaidCall) best.copy(
            explanation = best.explanation + " Paid call approval was provided for this request."
        ) else best.copy(
            explanation = best.explanation + " Ask the owner before placing any paid call."
        )
    }

    fun supportedProviders(): List<AlexCallProvider> = listOf(alaapCloud, link3)

    /** Paid PSTN calls remain blocked until a provider integration is explicitly connected. */
    fun mayPlacePaidCall(
        estimate: AlexCallEstimate,
        providerStatus: AlexProviderStatus,
        ownerApproved: Boolean,
        emergencyStopActive: Boolean
    ): Boolean {
        return !emergencyStopActive &&
            estimate.available &&
            estimate.route != AlexCallRoute.FREE_APP_TO_APP &&
            estimate.route != AlexCallRoute.NO_VERIFIED_ROUTE &&
            providerStatus == AlexProviderStatus.CONNECTED &&
            ownerApproved
    }
}
