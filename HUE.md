# Hue

An unofficial, restyled build of Signal for Android. Not affiliated with or endorsed by Signal Messenger LLC. Licensed under the GNU AGPLv3, like the original.

## Rules

- Change styling and layout only. Leave encryption, networking and database code as upstream has it.
- Work on the `hue` branch. Keep `main` identical to `signalapp/Signal-Android`.
- Mark changes inside upstream files with a `Hue:` comment, so merges are easy to follow.
- Never commit a signing key. It lives in the repository secret `HUE_SIGNING_KEY`, as `<password>:<base64 keystore>` (key alias `hue`).

## Updating

Sync `main` with upstream, merge it into `hue`, and push `hue`. Do this for every Signal release, and quickly for security fixes.
The 60-day expiry counts from the newest commit on `hue`, so a restyling commit resets it without bringing in Signal's fixes. Don't use the expiry warning as the reminder to update.

## Changed so far

- Own application ID (`io.github.rayjiangux.messenger`), name and default icon
- The welcome screen offers "Link your account" first on phones
- `.github/workflows/hue.yml` builds the app
- `HueColors.kt`: each chat's colour, from the colour picker or else its avatar colour. `Recipient.kt` uses it for the background and your bubbles. A picked wallpaper replaces the background, and a picked colour then goes on the bubbles
- `conversation/colors/ui/`, `ChatWallpaperFragment.java`: the picker sets and previews the whole chat's colour
- `ConversationTitleView.java`: the name, subtitle, verified mark and timer take black or white to suit the chat's colour
- `HueBlocks.kt` and `hue_conversation_list_block.xml`: the two newest unread, unmuted chats become blocks. The database is untouched, only the first page is reordered
- `MainNavigationBar.kt`, `MainToolbar.kt`, `MainActivity.kt`: floating menu, and the tab's main action in the top bar
- `AppSettingsScreen.kt`: the profile is a colour block
- Splash, notification and in-app logos use the three blocks
- `SignalTheme.kt`, `material3_colors*.xml`, `text_styles.xml`: black and white scheme and the typeface

## Design: Colour

- Every chat has its own colour, which fills the conversation background
- Your bubbles are black and theirs are white; a reply shows its quote in a shaded block inside the bubble
- In dark mode the background is a deep shade of the chat's colour and your bubbles are the bright one
- The two newest unread chats are big colour blocks at the top of the list; other unread chats are normal rows with a coloured count
- The bottom menu floats, and only the selected tab shows its label
- New chat is a pencil in the top bar
- Typeface: Bricolage Grotesque

## Not done yet

- In light mode the phone's own status bar icons stay dark, also over the dark green and purple chats
- Upstream is moving the chat list to Compose (`chatlist/`, a Labs switch for now). The blocks have to be rebuilt there when it becomes the default
- The camera shortcut on the chat list is gone; the camera is still inside each chat
- The alternate app icons in Appearance still use Signal's artwork. Replace or remove them before giving the app to anyone else
