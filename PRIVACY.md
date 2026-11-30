# Privacy

TileYou does not have an account, analytics, or a server. Nothing in the app is uploaded by TileYou.

The Play Store build does not request the call log, SMS, or the photo library. A photos tile shows a picture you pick. Message and music tiles use the notification listener. A calls tile opens the phone app. The build installed from GitHub can also read the call log, SMS, and photos you allow, while those switches are on.

The home layout, appearance choices, and an imported wallpaper are stored in the app's private files on the device.

Live tiles read other data only while their switch is on:

- **Calls.** The call log, to count new missed calls and show a name.
- **Messages.** SMS, plus notification counts, to show an unread count and one line.
- **Calendar.** Events, to show how many are left today and the next one.
- **Photos.** Images you allow, or one photo you pick, for the gallery tile.
- **Notifications.** A notification listener, used for the music session and message counts. Android requires this listener for media controls.

Turning a switch off makes TileYou stop reading that source. The system permission can remain granted so it can be turned on again without another prompt. You can still revoke it in system app settings.

TileYou launches other apps when you tap a tile or open system settings. Those apps have their own privacy practices.

Uninstalling TileYou removes its private storage, including the imported wallpaper and the home layout.
