package np.exendahal.summitlauncher;

import android.service.notification.NotificationListenerService;

/**
 * Empty on purpose: Android only shares the playing media sessions with an app whose notification listener the user
 * has allowed. Summit reads no notifications; {@link NowPlaying} uses this component's grant.
 */
public class MediaListener extends NotificationListenerService {
}
