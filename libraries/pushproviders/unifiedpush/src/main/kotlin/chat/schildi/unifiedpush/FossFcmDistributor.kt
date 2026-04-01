package chat.schildi.unifiedpush

import org.unifiedpush.android.embedded_fcm_distributor.EmbeddedDistributorReceiver
import org.unifiedpush.android.embedded_fcm_distributor.Gateway

class FossFcmDistributor: EmbeddedDistributorReceiver() {

    override val gateway = object : Gateway {
        // TODO: Replace with UCMeet VAPID public key once WebPush relay is set up at push.ucmeet.org
        override val vapid = "REPLACE_WITH_UCMEET_VAPID_KEY"

        override fun getEndpoint(token: String): String {
            // TODO: WebPush relay endpoint — pending UCMeet infrastructure setup
            return "https://push.ucmeet.org/wpfcm?t=$token"
        }
    }

}
