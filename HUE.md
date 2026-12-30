# Hue

The app is called **Squiggle** on the phone (`app_name`). The files, signing key and code comments keep the project's first name, Hue. The application ID must stay the same whatever the name is, or updates won't install over the app.

An unofficial, restyled build of Signal for Android. Not affiliated with or endorsed by Signal Messenger LLC. Licensed under the GNU AGPLv3, like the original.

**The `squiggle` branch is the main version.** It was called `hue` until 30 December 2026, when Ty made Squiggle the main version and had the branch renamed. Start all new work from the newest commit on `squiggle`. The box layout ("Bento") and the smaller size used to be trials on other branches and are now part of it. `hue-bento` was where Squiggle was built until then, and nothing new should start there. The `hue-bento`, `hue-design` and `claude/...` branches are older steps that `squiggle` already contains.

## Rules

- Change styling and layout only. Leave encryption, networking and database code as upstream has it.
- Work on the `squiggle` branch, or on a branch started from it. Keep `main` identical to `signalapp/Signal-Android`.
- Mark changes inside upstream files with a `Hue:` comment, so merges are easy to follow.
- Never commit a signing key. It lives in the repository secret `HUE_SIGNING_KEY`, as `<password>:<base64 keystore>` (key alias `hue`).

## Updating

Sync `main` with upstream, merge it into `squiggle`, and push `squiggle`. Do this for every Signal release, and quickly for security fixes.
The 60-day expiry counts from the newest commit on `squiggle`, so a restyling commit resets it without bringing in Signal's fixes. Don't use the expiry warning as the reminder to update.

## Changed so far

- Own application ID (`io.github.rayjiangux.messenger`), name and default icon
- The welcome screen offers "Link your account" first on phones
- `.github/workflows/hue.yml` builds the app
- `HueColors.kt`: each chat's colour, from the colour picker or else its avatar colour. `Recipient.kt` uses it for the background and your bubbles. A picked wallpaper replaces the background, and a picked colour then goes on the bubbles
- `conversation/colors/ui/`, `ChatWallpaperFragment.java`: the picker sets and previews the whole chat's colour
- `ConversationTitleView.java`: the name, subtitle, verified mark and timer take black or white to suit the chat's colour
- `HueBoxes.kt` and `hue_conversation_list_box.xml`: the pinned chats and the six newest unread, unmuted chats become boxes in a six-column grid (`ConversationListFragment.java`). The database is untouched, only the first page is reordered
- `ConversationListItem.java`: fills a box, shows its photo or video, and makes it as tall as its message needs. Boxes can't be swiped to archive; the long-press menu still does it
- `MainNavigationBar.kt`, `MainToolbar.kt`, `MainActivity.kt`: floating menu of separate boxes, the rounded top bar, and the tab's main action in it
- `ConversationItem.java`, `HueBoxesDrawable.kt`: divide a photo and its caption, or a voice message, into boxes (`getHueBoxLayout`). `ConversationItemBodyBubble.java` puts the text beside the photo when `getHuePhotoBesideTextBounds` finds that it fits. `Projection.cropTo` keeps the colour drawing in step with those boxes
- `V2ConversationItemShape.kt`, `dimens.xml`: corners and spacing of messages. Text messages and all others are drawn by separate code, so both have to change together
- `V2ConversationItemTextOnlyViewHolder.kt`: `presentBodySize` makes the newest message large
- `HuePreferences.kt`: Hue's own settings, in a plain preferences file apart from Signal's storage. "Large newest message" in a chat's three-dot menu (`ConversationOptionsMenu.kt`) turns the large message off for all chats
- `ShrinkWrapLinearLayout.kt`: `BoxWidth` widens text messages in steps so that they line up
- `HueBoxToolbar.kt`, `v2_conversation_fragment.xml`: the boxes in a chat's top bar. `conversation_input_panel.xml`, `InputPanel.java`: the message field and the button beside it as boxes. Both take their colour from `HueColors.boxColor`
- `ConversationItemDecorations.kt`, `ConversationTypingView.java`, `PinnedMessagesComponent.kt`: the date labels, unread marker, typing indicator and pinned message bar take `HueColors.boxColor` too. Their shapes are Signal's
- `HueColors.selectionColor`, `searchResultColor` and `cursorColor`: selected text, mentions, search results and the cursor in the chat's colour (`ComposeText.setHueColors`, `createSearchResultStyles`). `setHueBoxColor` in `ConversationItem.java` does the same for the round icons beside a message, such as the one for replies
- `HueScale.kt`: everything is drawn at 92% of Signal's size, text too. Change `SCALE` to adjust it. `BaseActivity.java` lowers the screen density for layouts and Compose. `DimensionUnit.java` and `ViewUtil.java` convert dp in code and use the same density. New code must not use `Resources.getSystem().displayMetrics.density`, or its sizes don't match the rest. Heights of Android's own bars go through `HueScale.systemDimensionPixelSize`, because they don't shrink. Activities that don't extend `BaseActivity` keep Signal's size: registration, restoring a PIN, the username QR scanner, and picking a place, an avatar or a wallpaper picture
- `hue_conversation_toolbar_height`: a chat's top bar is 46dp, Signal's is 64dp; `conversation_compose_height` is 42dp (matching the send button box) and `MainToolbar` is 44dp, all with `hue_bar_corner_radius` (16dp). `limitTextToBox` in `ConversationTitleView.java` stops a chat's name and subtitle from growing with the phone's font size once they fill their box; otherwise the largest sizes would be cut off
- `InputPanel.java`: the button beside the message field answers to taps in the empty space around its box as well (`updateHueButtonTouchArea`). The box is 39dp on screen, and Android asks for 48dp to tap on
- `strings.xml`: the message field says "Squiggle message". Translations still say Signal
- `ReactionsConversationView.java`, `reaction_pill_background.xml`: reactions as boxes. In a text message they sit in a notch: `arrangeReactions` in `V2ConversationItemTextOnlyViewHolder.kt` decides, `HueBoxNotch.kt` cuts the box and `EmojiTextView.wrapAroundNotch` keeps the text out of it. All other messages reserve room beside them in `setHueReactionMargins`, which also places them with a negative margin. A `toEndOf` rule would add the message's own margin and push them off screen
- `EmojiTextView.kt`: text that shrinks to its longest line keeps 3px to spare (`applyLetterSpacingWidthFix`, `shrinkToLongestLine`, `fitToNotch`), also with negative letter spacing. Any narrower and short messages break onto an extra line
- `HueFont.kt`, `hue_font.xml`, `HueFontSwitch.kt`: the "Squiggle font" switch under Settings > Appearance, on by default. Off means the phone's own typeface everywhere. Layouts and styles name `?attr/hueFont`, `hueFontMedium`, `hueFontSemibold` or `hueFontBold`, never `@font/hue`. `HueFontSwitch` sets those attributes on every activity's theme and reopens the open screens when the switch changes; without it, they fall back to the phone's typeface. Code calls `HueFont.getTypeface`, and Compose gets it from `SignalTheme`. Text drawn on pictures and in notifications isn't covered. A view with `textFontWeight` has to name the typeface itself: AppCompat 1.7.1 ignores the weight if only the view's `textAppearance` names it. Plain messages were like that and replies weren't, and after a change of font on Ty's Samsung only the plain messages turned to the phone's font
- `core/ui` `text_styles.xml`, `SpanUtil.java` and `fontFamily` in the layouts: the typeface everywhere the phone's own used to show, such as names, dates and bold parts of a line
- `AppSettingsScreen.kt`: the profile is a colour block
- The logo is Loop: one pen line with two loops, black on light blue (`ic_launcher_*`). The opening screen (`ic_splash*`), in-app logos (`ic_signal_logo_*`) and notification icon (`ic_notification*.png`) are the same line without the blue square. Every file has its own copy of the shape, so a change has to be made in all of them, the PNGs too
- `SignalTheme.kt`, `material3_colors*.xml`, `text_styles.xml`: black and white scheme and the typeface. The copies of `text_styles.xml` in `values-v21` and `values-v28` replace those styles on newer phones, so the typeface has to be in all three

## Design: Colour

- Every chat has its own colour, which fills the conversation background
- Your bubbles are black and theirs are white; a reply shows its quote in a shaded block inside the bubble
- Every message is a box with the same rounded corners and the same space around it, also when one person sends several
- The top bar of a chat is a box for each part: back, name, and buttons. The message field and its button are boxes too
- Message boxes are 120dp, 240dp or full width, so they line up. Names above messages are black or white, not a colour per person
- A photo and its text are two boxes side by side. The text goes below the photo if it is too long for that, and also with albums and looping videos. A reply's name and quote are a box above the photo. The play button and the waveform of a voice message are two boxes as well, unless it has text or a reply with it. Each reaction is a box of its own. A text message wraps around it: the top corner towards the middle of the screen is cut out, with an even gap (Ty's sketch). Next to a message too short for that, and next to photos, voice messages and replies, it sits beside the message. Yours and everyone else's look the same. In dark mode they are a shade of the chat's colour just above the background (`HueColors.reactionColor`), darker than a message; in light mode they are white
- The newest message is large, bold and full width if someone else sent it, it is text only and it is at most 60 characters
- In dark mode the background is a deep shade of the chat's colour, the boxes on it a lighter shade of the same, your bubbles the bright colour, and the large newest message white
- Pinned chats (up to Signal's limit of four) are colour boxes at the top of the list and keep their place. Unread chats are boxes below them, newest first, and go back to being normal rows once read. A box grows with its message, up to 5 to 7 lines, and boxes side by side match in height
- The list has no "Pinned" or "Chats" headings; the screen's title already says Chats. Three small coloured blocks mark where the boxes end (`HueBoxDivider.kt`)
- All other chats are normal rows, muted ones too. So are unread chats past the sixth, with a coloured count
- The bottom menu is three floating boxes, and only the selected tab shows its label
- On an unfolded phone the list is one black pane with rounded corners, from the title to the menu, with the same space around it as the conversation (`rememberMainPaneMetrics` in `MainActivity.kt`)
- The top bar is a rounded grey box on every tab, and doesn't change when the list scrolls
- New chat is a pencil in the top bar
- Typeface: Google Sans Text, or the phone's own with "Squiggle font" off. It is the small-size design of Google Sans 14.000 (github.com/googlefonts/googlesans, SIL Open Font License): the variable font from Google Fonts fixed at `opsz` 17, `GRAD` 0 and weights 400, 500, 600 and 700, as `hue_*.ttf`. Only Latin, Greek, Cyrillic and symbols are kept, to save space; other scripts show in the phone's typeface. It was Bricolage Grotesque until 30 December 2026

## Not done yet

- When a message other than plain text is held down, its reactions are hidden until the menu closes
- A voice message shows as text in its box
- In light mode the phone's own status bar icons stay dark, also over the dark green and purple chats
- Upstream is moving the chat list to Compose (`chatlist/`, a Labs switch for now). The boxes have to be rebuilt there when it becomes the default
- The camera shortcut on the chat list is gone; the camera is still inside each chat
- The alternate app icons in Appearance still use Signal's artwork. Replace or remove them before giving the app to anyone else
