/*
 * Copyright 2023 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.v2.items

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.BackgroundColorSpan
import android.text.style.CharacterStyle
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.marginEnd
import androidx.core.view.marginStart
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.RecyclerView
import org.signal.core.models.recipients.RecipientId
import org.signal.core.ui.HueFont
import org.signal.core.ui.util.ThemeUtil
import org.signal.core.ui.util.ViewUtil
import org.signal.core.util.StringUtil
import org.signal.core.util.dp
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.components.mention.MentionAnnotation
import org.thoughtcrime.securesms.conversation.BodyBubbleLayoutTransition
import org.thoughtcrime.securesms.conversation.ConversationAdapterBridge
import org.thoughtcrime.securesms.conversation.ConversationItemDisplayMode
import org.thoughtcrime.securesms.conversation.ConversationMessage
import org.thoughtcrime.securesms.conversation.HuePreferences
import org.thoughtcrime.securesms.conversation.colors.ChatColors
import org.thoughtcrime.securesms.conversation.colors.HueColors
import org.thoughtcrime.securesms.conversation.mutiselect.Multiselect
import org.thoughtcrime.securesms.conversation.mutiselect.MultiselectPart
import org.thoughtcrime.securesms.conversation.mutiselect.Multiselectable
import org.thoughtcrime.securesms.conversation.v2.computed.FormattedDate
import org.thoughtcrime.securesms.conversation.v2.data.ConversationMessageElement
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.database.model.MmsMessageRecord
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.util.InterceptableLongClickCopyLinkSpan
import org.thoughtcrime.securesms.util.LongClickMovementMethod
import org.thoughtcrime.securesms.util.MAX_BODY_DISPLAY_LENGTH
import org.thoughtcrime.securesms.util.PlaceholderURLSpan
import org.thoughtcrime.securesms.util.Projection
import org.thoughtcrime.securesms.util.ProjectionList
import org.thoughtcrime.securesms.util.SearchUtil
import org.thoughtcrime.securesms.util.SignalLocalMetrics
import org.thoughtcrime.securesms.util.VibrateUtil
import org.thoughtcrime.securesms.util.adapter.mapping.MappingModel
import org.thoughtcrime.securesms.util.hasExtraText
import org.thoughtcrime.securesms.util.hasNoBubble
import org.thoughtcrime.securesms.util.isBodyTruncated
import org.thoughtcrime.securesms.util.isScheduled
import org.thoughtcrime.securesms.util.visible
import java.util.Locale
import org.signal.core.ui.R as CoreUiR

/**
 * Represents a text-only conversation item.
 */
open class V2ConversationItemTextOnlyViewHolder<Model : MappingModel<Model>>(
  private val binding: V2ConversationItemTextOnlyBindingBridge,
  private val conversationContext: V2ConversationContext,
  footerDelegate: V2FooterPositionDelegate = V2FooterPositionDelegate(binding)
) : V2ConversationItemViewHolder<Model>(binding.root, conversationContext), Multiselectable, InteractiveConversationElement, Observer<Recipient> {

  companion object {
    private const val CONDENSED_MODE_MAX_LINES = 3

    /** Hue: the newest message is large and bold if it is someone else's and no longer than this. */
    private const val LARGE_BODY_MAX_LENGTH = 60
    private const val LARGE_BODY_SCALE = 1.6f

    /** Hue: with less room than this beside a notch, there would be a word or less on a line. */
    private val MIN_WIDTH_BESIDE_NOTCH = 90.dp

    private const val LARGE_FOOTER_COLOR = 0xFF5D5966.toInt()

    private val footerCorners = Projection.Corners(18f.dp)
    private val transparentChatColors = ChatColors.forColor(ChatColors.Id.NotSet, Color.TRANSPARENT)
  }

  private var messageId: Long = Long.MAX_VALUE

  private val projections = ProjectionList()
  private val dispatchTouchEventListener = V2OnDispatchTouchEventListener(conversationContext, binding)

  override lateinit var conversationMessage: ConversationMessage

  override val root: ViewGroup = binding.root
  override val bubbleView: View = binding.bodyWrapper

  override val bubbleViews: List<View> = listOfNotNull(
    binding.bodyWrapper,
    binding.footerDate,
    binding.footerExpiry,
    binding.deliveryStatus,
    binding.footerBackground,
    binding.footerPinned,
    binding.footerStarred
  )

  override val reactionsView: View = binding.reactions
  override val quotedIndicatorView: View? = null
  override val replyView: View = binding.reply
  override val contactPhotoHolderView: View? = binding.senderPhoto
  override val badgeImageView: View? = binding.senderBadge

  private var reactionMeasureListener: ReactionMeasureListener = ReactionMeasureListener()
  private var formattedDate: FormattedDate? = null
  private var isLarge = false

  // Hue: asked for by name, rather than read from the view, so that a message never shows in whatever the view fell back to
  private val bodyTypeface: Typeface? by lazy { HueFont.getTypeface(context, HueFont.Weight.MEDIUM) }
  private val largeBodyTypeface: Typeface? by lazy { HueFont.getTypeface(context, HueFont.Weight.BOLD) }

  private val bodyBubbleDrawable = ChatColorsDrawable(conversationContext::getChatColorsData)
  private val footerDrawable = ChatColorsDrawable(conversationContext::getChatColorsData)
  private val senderDrawable = ChatColorsDrawable(conversationContext::getChatColorsData)
  private val bodyBubbleLayoutTransition = BodyBubbleLayoutTransition()
  private val footerFadeTransition = V2FooterFadeTransition()
  private val bubbleBoundsAnimator = V2BubbleBoundsAnimator(binding.bodyWrapper)

  private val gestureDetector = GestureDetector(
    context,
    object : GestureDetector.SimpleOnGestureListener() {
      override fun onDoubleTap(e: MotionEvent): Boolean {
        if (conversationContext.selectedItems.isEmpty()) {
          conversationContext.clickListener.onItemDoubleClick(getMultiselectPartForLatestTouch())
          return true
        }
        return false
      }
    }
  )

  protected lateinit var shape: V2ConversationItemShape.MessageShape

  private val replyDelegate = object : V2ConversationItemLayout.OnMeasureListener {
    override fun onPreMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = Unit

    override fun onPostMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int): Boolean {
      return false
    }
  }

  init {
    // Hue: first, because the footer goes by how the text is wrapped
    binding.root.addOnMeasureListener(reactionMeasureListener)
    binding.root.addOnMeasureListener(footerDelegate)
    binding.bodyWrapper.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
      val wrapperHeight = bottom - top
      val yTranslation = (wrapperHeight - 38.dp) / 2f
      binding.reply.translationY = -yTranslation
    }

    binding.root.onDispatchTouchEventListener = dispatchTouchEventListener

    binding.body.setOnTouchListener { _, event -> gestureDetector.onTouchEvent(event) }
    binding.root.setOnTouchListener { _, event -> gestureDetector.onTouchEvent(event) }
    val passthroughClickListener = PassthroughClickListener()
    binding.body.setOnClickListener {
      if (conversationContext.selectedItems.isEmpty()) {
        passthroughClickListener.onClick(it)
      } else {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }
    binding.body.setOnLongClickListener(passthroughClickListener)
    binding.root.setOnClickListener {
      if (conversationContext.selectedItems.isEmpty()) {
        onBubbleClicked()
      } else {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }
    binding.root.setOnLongClickListener {
      conversationContext.clickListener.onItemLongClick(binding.root, getMultiselectPartForLatestTouch())

      true
    }

    binding.body.isFocusable = false
    binding.body.setTextSize(TypedValue.COMPLEX_UNIT_SP, SignalStore.settings.messageFontSize.toFloat())
    binding.body.movementMethod = LongClickMovementMethod.getInstance(context)

    if (binding.isIncoming) {
      binding.body.setMentionBackgroundTint(ContextCompat.getColor(context, if (ThemeUtil.isDarkTheme(context)) CoreUiR.color.core_grey_60 else CoreUiR.color.core_grey_20))
    } else {
      binding.body.setMentionBackgroundTint(ContextCompat.getColor(context, R.color.transparent_black_25))
    }

    binding.bodyWrapper.background = bodyBubbleDrawable
    binding.bodyWrapper.layoutTransition = bodyBubbleLayoutTransition

    binding.footerBackground.background = footerDrawable
    binding.footerDate.setOnClickListener {
      if (conversationContext.selectedItems.isEmpty()) {
        passthroughClickListener.onClick(it)
      } else {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }
    binding.footerDate.setOnLongClickListener(passthroughClickListener)
  }

  override fun invalidateChatColorsDrawable(coordinateRoot: ViewGroup) {
    invalidateBodyBubbleDrawable(coordinateRoot)
    invalidateFooterDrawable(coordinateRoot)
  }

  override fun bind(model: Model) {
    var hasProcessedSupportedPayload = false

    binding.bodyWrapper.layoutTransition = if (conversationContext.isParentInScroll) {
      null
    } else {
      bodyBubbleLayoutTransition
    }

    if (ConversationAdapterBridge.PAYLOAD_PARENT_SCROLLING in payload) {
      if (payload.size == 1) {
        return
      } else {
        hasProcessedSupportedPayload = true
      }
    }

    val isSameMessage = this::conversationMessage.isInitialized &&
      model is ConversationMessageElement &&
      model.conversationMessage.messageRecord.id == conversationMessage.messageRecord.id

    val rootLayoutTransition = if (isSameMessage) footerFadeTransition else null
    if (binding.root.layoutTransition !== rootLayoutTransition) {
      binding.root.layoutTransition = rootLayoutTransition
    }

    if (isSameMessage) {
      bubbleBoundsAnimator.animateNextLayout()
    } else {
      bubbleBoundsAnimator.cancel()
    }

    binding.deliveryStatus?.setAnimateStateChanges(isSameMessage)

    check(model is ConversationMessageElement)

    if (this::conversationMessage.isInitialized) {
      conversationMessage.messageRecord.fromRecipient.live().removeObserver(this)
    }

    conversationMessage = model.conversationMessage
    if (conversationMessage.threadRecipient.isGroup) {
      conversationMessage.messageRecord.fromRecipient.live().observe(conversationContext.lifecycleOwner, this)
    }

    shape = shapeDelegate.setMessageShape(
      currentMessage = conversationMessage.messageRecord,
      isGroupThread = conversationMessage.threadRecipient.isGroup,
      adapterPosition = bindingAdapterPosition
    )

    isLarge = isLargeMessage()

    if (ConversationAdapterBridge.PAYLOAD_TIMESTAMP in payload) {
      if (conversationMessage.computedProperties.formattedDate != formattedDate) {
        presentDate()
      }
      hasProcessedSupportedPayload = true
    }

    if (ConversationAdapterBridge.PAYLOAD_NAME_COLORS in payload) {
      presentSender()
      hasProcessedSupportedPayload = true
    }

    if (V2Payload.SEARCH_QUERY_UPDATED in payload) {
      presentBody()
      hasProcessedSupportedPayload = true
    }

    if (ConversationAdapterBridge.PAYLOAD_PULSE in payload) {
      hasProcessedSupportedPayload = true
    }

    if (hasProcessedSupportedPayload && V2Payload.WALLPAPER !in payload) {
      return
    }

    presentBody()
    presentDate()
    presentDeliveryStatus()
    presentFooterBackground()
    presentFooterPinned()
    presentFooterStarred()
    presentStarredSource()
    presentFooterExpiry()
    presentFooterEndPadding()
    presentAlert()
    presentSender()
    presentReactions()

    bodyBubbleDrawable.setCorners(shapeDelegate.cornersLTR)
    if (binding.body.isJumbomoji) {
      bodyBubbleDrawable.setLocalChatColors(transparentChatColors)
    } else if (binding.isIncoming) {
      bodyBubbleDrawable.setLocalChatColors(ChatColors.forColor(ChatColors.Id.NotSet, if (isWhiteBox()) Color.WHITE else themeDelegate.getBodyBubbleColor(conversationMessage)))
    } else {
      bodyBubbleDrawable.clearLocalChatColors()
    }

    binding.reply.setBackgroundColor(themeDelegate.getReplyIconBackgroundColor(conversationMessage))
    binding.reply.imageTintList = ColorStateList.valueOf(themeDelegate.getReplyIconColor(conversationMessage))

    itemView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
      topMargin = shape.topPadding.toInt()
      bottomMargin = shape.bottomPadding.toInt()
    }
  }

  override fun getAdapterPosition(recyclerView: RecyclerView): Int = bindingAdapterPosition

  override fun getSnapshotProjections(coordinateRoot: ViewGroup, clipOutMedia: Boolean): ProjectionList {
    return getSnapshotProjections(coordinateRoot, clipOutMedia, true)
  }

  override fun getSnapshotProjections(coordinateRoot: ViewGroup, clipOutMedia: Boolean, outgoingOnly: Boolean): ProjectionList {
    projections.clear()

    if (outgoingOnly && binding.isIncoming) {
      return projections
    }

    projections.add(
      Projection.relativeToParent(
        coordinateRoot,
        binding.bodyWrapper,
        shapeDelegate.cornersLTR
      ).translateX(binding.bodyWrapper.translationX).translateY(root.translationY)
    )

    return projections
  }

  override fun getSnapshotStrategy(): InteractiveConversationElement.SnapshotStrategy {
    return V2ConversationItemSnapshotStrategy(binding)
  }

  /**
   * Note: This is not necessary for CFV2 Text-Only items because the background is rendered by
   * [ChatColorsDrawable]
   */
  override fun getColorizerProjections(coordinateRoot: ViewGroup): ProjectionList {
    projections.clear()

    return projections
  }

  override fun getTopBoundaryOfMultiselectPart(multiselectPart: MultiselectPart): Int {
    return root.top
  }

  override fun getBottomBoundaryOfMultiselectPart(multiselectPart: MultiselectPart): Int {
    return root.bottom
  }

  override fun getMultiselectPartForLatestTouch(): MultiselectPart {
    return conversationMessage.multiselectCollection.asSingle().singlePart
  }

  override fun getHorizontalTranslationTarget(): View? {
    return if (conversationMessage.messageRecord.isOutgoing) {
      null
    } else if (conversationMessage.threadRecipient.isGroup) {
      binding.senderPhoto
    } else {
      binding.bodyWrapper
    }
  }

  override fun hasNonSelectableMedia(): Boolean = false
  private fun invalidateFooterDrawable(coordinateRoot: ViewGroup) {
    if (footerDrawable.isSolidColor()) {
      return
    }

    val projection = Projection.relativeToParent(
      coordinateRoot,
      binding.footerBackground,
      shapeDelegate.cornersLTR
    )

    footerDrawable.applyMaskProjection(projection)
    projection.release()
  }

  private fun invalidateBodyBubbleDrawable(coordinateRoot: ViewGroup) {
    val corners: Projection.Corners = if (ViewUtil.isLtr(coordinateRoot)) {
      shapeDelegate.cornersLTR
    } else {
      shapeDelegate.cornersRTL
    }

    bodyBubbleDrawable.setCorners(corners.toRadii())

    if (bodyBubbleDrawable.isSolidColor()) {
      return
    }

    val projection = Projection.relativeToParent(
      coordinateRoot,
      binding.bodyWrapper,
      corners
    )

    bodyBubbleDrawable.applyMaskProjection(projection)
    projection.release()
  }

  private fun MessageRecord.buildMessageId(): Long {
    return if (isMms) -id else id
  }

  private fun presentBody() {
    binding.body.setTextColor(bodyColor())
    binding.body.setLinkTextColor(bodyColor())

    val record = conversationMessage.messageRecord
    var styledText: Spannable = conversationMessage.getDisplayBody(context)
    if (conversationContext.isMessageRequestAccepted) {
      linkifyMessageBody(styledText)
    }

    styledText = SearchUtil.getHighlightedSpan(Locale.getDefault(), { createSearchResultStyles() }, styledText, conversationContext.searchQuery, SearchUtil.MATCH_ALL)
    if (record.hasExtraText()) {
      binding.body.setOverflowText(getLongMessageSpan())
      val trimmedLength = StringUtil.trim(styledText).length
      binding.body.setMaxLength(minOf(MAX_BODY_DISPLAY_LENGTH, trimmedLength - 2))
    } else {
      binding.body.setOverflowText(null)
      binding.body.setMaxLength(-1)
    }

    if (isContentCondensed()) {
      binding.body.maxLines = CONDENSED_MODE_MAX_LINES
    } else {
      binding.body.maxLines = Integer.MAX_VALUE
    }

    val bodyText = StringUtil.trim(styledText)

    presentBodySize()
    binding.body.visible = bodyText.isNotEmpty()
    binding.body.text = bodyText
  }

  /** Hue: in the chat's colour. */
  private fun createSearchResultStyles(): Array<CharacterStyle> {
    val color = HueColors.searchResultColor(context, conversationMessage.threadRecipient, conversationMessage.messageRecord.isOutgoing)
    return arrayOf(BackgroundColorSpan(color), ForegroundColorSpan(HueColors.onColor(color)))
  }

  /** Hue: the newest message is large, if it is someone else's and short. In dark mode it is also a white box. */
  private fun isLargeMessage(): Boolean {
    val record = conversationMessage.messageRecord
    return binding.isIncoming &&
      bindingAdapterPosition == 0 &&
      HuePreferences.isNewestMessageLarge(context) &&
      conversationContext.displayMode is ConversationItemDisplayMode.Standard &&
      !conversationMessage.threadRecipient.isReleaseNotes &&
      !record.isRemoteDelete &&
      !record.hasNoBubble(context) &&
      !record.hasExtraText() &&
      StringUtil.trim(conversationMessage.getDisplayBody(context)).length in 1..LARGE_BODY_MAX_LENGTH
  }

  private fun isWhiteBox(): Boolean = isLarge && conversationContext.hasWallpaper() && ThemeUtil.isDarkTheme(context)

  private fun bodyColor(): Int = if (isWhiteBox()) Color.BLACK else themeDelegate.getBodyTextColor(conversationMessage)

  private fun footerColor(): Int = if (isWhiteBox()) LARGE_FOOTER_COLOR else themeDelegate.getFooterForegroundColor(conversationMessage)

  /** Hue: has to come before the text is set, because emoji are scaled from the size at that time. */
  private fun presentBodySize() {
    val size = SignalStore.settings.messageFontSize.toFloat()
    binding.body.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isLarge) size * LARGE_BODY_SCALE else size)
    binding.body.typeface = if (isLarge) largeBodyTypeface else bodyTypeface
    binding.body.letterSpacing = if (isLarge) -0.03f else -0.01f

    if (binding.isIncoming) {
      binding.body.setMentionBackgroundTint(HueColors.selectionColor(context, conversationMessage.threadRecipient, onOwnBubble = false))
    }

    (binding.bodyWrapper as? ShrinkWrapLinearLayout)?.boxWidth = when {
      conversationMessage.messageRecord.hasNoBubble(context) -> ShrinkWrapLinearLayout.BoxWidth.CONTENT
      isLarge -> ShrinkWrapLinearLayout.BoxWidth.FULL
      else -> ShrinkWrapLinearLayout.BoxWidth.STEPS
    }
  }

  /**
   * Hue: the reactions go in a notch in the message's top corner, towards the middle of the screen. If the text is too
   * short to go around them, they go beside the message instead.
   */
  private fun arrangeReactions(rowWidth: Int) {
    val reactionsWidth = binding.reactions.widthBesideMessage
    val margin = if (isLarge) 16.dp else 48.dp

    if (reactionsWidth == 0) {
      binding.body.clearNotch()
      setNotch(null)
      setBodyMargin(margin)
      return
    }

    val gap = context.resources.getDimensionPixelSize(R.dimen.hue_message_box_gap)
    val padding = context.resources.getDimensionPixelSize(R.dimen.message_bubble_horizontal_padding)
    val topPadding = context.resources.getDimensionPixelSize(R.dimen.message_bubble_top_padding)
    val notchHeight = binding.reactions.measuredHeight + gap

    val otherMargin = when {
      binding.isIncoming -> if (binding.senderPhoto?.isGone != false) 16.dp else 48.dp
      else -> if (binding.alert?.isVisible == true) 48.dp else 16.dp
    }
    val maxTextWidth = rowWidth - margin - otherMargin - 2 * padding

    val nameView = binding.senderNameWithLabel?.takeIf { it.isVisible }
    val textTop = if (nameView != null) {
      nameView.measure(
        View.MeasureSpec.makeMeasureSpec(maxOf(0, maxTextWidth + 2 * padding - reactionsWidth), View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
      )
      topPadding + nameView.measuredHeight + 1.dp
    } else {
      topPadding
    }

    val isNotched = !conversationMessage.messageRecord.hasNoBubble(context) &&
      maxTextWidth - reactionsWidth >= MIN_WIDTH_BESIDE_NOTCH &&
      binding.body.wrapAroundNotch(
        maxTextWidth = maxTextWidth,
        notchWidth = reactionsWidth,
        notchHeight = notchHeight + 4.dp - textTop,
        atStart = !binding.isIncoming
      )

    if (isNotched) {
      val radius = context.resources.getDimension(R.dimen.message_corner_radius)
      setNotch(HueBoxNotch(reactionsWidth.toFloat(), notchHeight.toFloat(), radius, gap.toFloat(), onLeft = binding.isIncoming != ViewUtil.isLtr(context)))
      setBodyMargin(margin)
    } else {
      binding.body.clearNotch()
      setNotch(null)
      setBodyMargin(maxOf(margin, reactionsWidth + 16.dp))
    }
  }

  private fun setNotch(notch: HueBoxNotch?) {
    bodyBubbleDrawable.notch = notch

    val nameView = binding.senderNameWithLabel
    val nameMargin = notch?.width?.toInt() ?: 0
    if (nameView != null && nameView.marginEnd != nameMargin) {
      nameView.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginEnd = nameMargin }
    }

    val message = binding.bodyWrapper.id
    val unset = ConstraintLayout.LayoutParams.UNSET
    val params = binding.reactions.layoutParams as ConstraintLayout.LayoutParams
    if (binding.isIncoming) {
      val startToEnd = if (notch == null) message else unset
      if (params.startToEnd != startToEnd) {
        params.startToEnd = startToEnd
        params.endToEnd = if (notch == null) unset else message
        binding.reactions.layoutParams = params
      }
    } else {
      val endToStart = if (notch == null) message else unset
      if (params.endToStart != endToStart) {
        params.endToStart = endToStart
        params.startToStart = if (notch == null) unset else message
        binding.reactions.layoutParams = params
      }
    }
  }

  private fun setBodyMargin(margin: Int) {
    if (binding.isIncoming) {
      if (binding.bodyWrapper.marginEnd != margin) {
        binding.bodyWrapper.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginEnd = margin }
      }
    } else if (binding.bodyWrapper.marginStart != margin) {
      binding.bodyWrapper.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginStart = margin }
    }
  }

  private fun linkifyMessageBody(messageBody: Spannable) {
    V2ConversationItemUtils.linkifyUrlLinks(messageBody, conversationContext.selectedItems.isEmpty(), conversationContext.clickListener::onUrlClicked, conversationMessage.messageRecord.isBodyTruncated())

    if (conversationMessage.hasStyleLinks()) {
      val isReleaseNotes = conversationMessage.threadRecipient.isReleaseNotes
      val linkColor = if (isReleaseNotes || isWhiteBox()) {
        bodyColor()
      } else {
        ContextCompat.getColor(getContext(), CoreUiR.color.signal_accent_primary)
      }
      val underline = isReleaseNotes
      messageBody.getSpans(0, messageBody.length, PlaceholderURLSpan::class.java).forEach { placeholder ->
        val start = messageBody.getSpanStart(placeholder)
        val end = messageBody.getSpanEnd(placeholder)
        val span: URLSpan = InterceptableLongClickCopyLinkSpan(
          placeholder.value,
          conversationContext.clickListener::onUrlClicked,
          linkColor,
          underline
        )

        messageBody.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      }
    }

    MentionAnnotation.getMentionAnnotations(messageBody).forEach { annotation ->
      messageBody.setSpan(
        MentionClickableSpan(RecipientId.from(annotation.value)),
        messageBody.getSpanStart(annotation),
        messageBody.getSpanEnd(annotation),
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
      )
    }
  }

  private fun getLongMessageSpan(): CharSequence {
    val message = context.getString(R.string.ConversationItem_read_more)
    val span = SpannableStringBuilder(message)

    span.setSpan(ReadMoreSpan(), 0, span.length, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
    return span
  }

  private inner class MentionClickableSpan(
    private val recipientId: RecipientId
  ) : ClickableSpan() {
    override fun onClick(widget: View) {
      if (conversationContext.selectedItems.isEmpty()) {
        VibrateUtil.vibrateTick(context)
        conversationContext.clickListener.onGroupMemberClicked(recipientId, conversationMessage.threadRecipient.requireGroupId())
      } else {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }

    override fun updateDrawState(ds: TextPaint) = Unit
  }

  private inner class ReadMoreSpan : ClickableSpan() {
    override fun onClick(widget: View) {
      if (conversationContext.selectedItems.isEmpty()) {
        conversationContext.clickListener.onMoreTextClicked(
          conversationMessage.threadRecipient.id,
          conversationMessage.messageRecord.id,
          conversationMessage.messageRecord.isMms
        )
      } else {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }

    override fun updateDrawState(ds: TextPaint) {
      ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
    }
  }

  private fun isContentCondensed(): Boolean {
    return conversationContext.displayMode is ConversationItemDisplayMode.Condensed && conversationContext.getPreviousMessage(bindingAdapterPosition) == null
  }

  private fun presentFooterExpiry() {
    val timer = binding.footerExpiry
    val record = conversationMessage.messageRecord
    if (record.expiresIn > 0) {
      timer.setColorFilter(footerColor(), PorterDuff.Mode.SRC_IN)

      timer.visible = true
      timer.setPercentComplete(0f)

      if (record.expireStarted > 0) {
        timer.setExpirationTime(record.expireStarted, record.expiresIn)
        timer.startAnimation()

        if (record.expireStarted + record.expiresIn <= System.currentTimeMillis()) {
          AppDependencies.expiringMessageManager.checkSchedule()
        }
      } else if (!record.isOutgoing && !record.isMediaPending) {
        conversationContext.onStartExpirationTimeout(record)
      }
    } else {
      timer.stopAnimation()
      timer.visible = false
    }
  }

  private fun presentFooterPinned() {
    val pinned = binding.footerPinned
    pinned.setColorFilter(footerColor(), PorterDuff.Mode.SRC_IN)
    pinned.visible = conversationMessage.messageRecord.pinnedUntil > 0
  }

  private fun presentFooterStarred() {
    val starred = binding.footerStarred
    starred.setColorFilter(footerColor(), PorterDuff.Mode.SRC_IN)
    starred.visible = conversationMessage.messageRecord.isStarred
  }

  private fun presentStarredSource() {
    val wrapper = binding.starredSourceWrapper ?: return
    val sourceView = binding.starredSource ?: return

    if (conversationContext.displayMode is ConversationItemDisplayMode.Starred) {
      val senderName = conversationMessage.messageRecord.fromRecipient.getShortDisplayName(context)
      val chatName = conversationMessage.threadRecipient.getShortDisplayName(context)
      sourceView.text = context.getString(R.string.StarredMessages__s_chevron_s, senderName, chatName)
      wrapper.visible = true
      binding.starredSourceAvatar?.setAvatar(conversationContext.requestManager, conversationMessage.messageRecord.fromRecipient, false)
    } else {
      wrapper.visible = false
    }
  }

  private fun presentFooterEndPadding() {
    binding.footerSpace?.visibility = if (isForcedFooter() || shape.isEndingShape) {
      View.INVISIBLE
    } else {
      View.GONE
    }
  }

  private fun presentSender() {
    val isStarredMode = conversationContext.displayMode is ConversationItemDisplayMode.Starred
    if (conversationMessage.threadRecipient.isGroup && !isStarredMode) {
      presentSenderPhoto()
      presentSenderBadge()
      presentSenderNameWithLabel()
    } else {
      binding.senderPhoto?.visible = false
      binding.senderBadge?.visible = false
      binding.senderNameWithLabel?.visible = false
    }
  }

  private fun presentSenderPhoto() {
    val photoView = binding.senderPhoto ?: return

    photoView.apply {
      visibility = if (shape.isEndingShape) View.VISIBLE else View.INVISIBLE
      setAvatar(conversationContext.requestManager, conversationMessage.messageRecord.fromRecipient, false)

      setOnClickListener {
        if (conversationContext.selectedItems.isEmpty()) {
          conversationContext.clickListener.onGroupMemberClicked(
            conversationMessage.messageRecord.fromRecipient.id,
            conversationMessage.threadRecipient.requireGroupId()
          )
        } else {
          conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
        }
      }
    }
  }

  private fun presentSenderBadge() {
    val badgeView = binding.senderBadge ?: return

    badgeView.apply {
      visible = shape.isEndingShape
      setBadgeFromRecipient(conversationMessage.messageRecord.fromRecipient, conversationContext.requestManager)
    }
  }

  private fun presentSenderNameWithLabel() {
    val nameWithLabelView = binding.senderNameWithLabel ?: return

    if (!shape.isStartingShape) {
      nameWithLabelView.visible = false

      binding.body.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        topMargin = context.resources.getDimensionPixelSize(R.dimen.message_bubble_top_padding)
      }
      return
    }

    val sender = conversationMessage.messageRecord.fromRecipient
    val tintColor = bodyColor() // Hue: the photo tells people apart, the name just has to read well

    nameWithLabelView.apply {
      bind(sender.getDisplayName(context), tintColor, conversationMessage.memberLabel)
      visible = true
    }

    binding.body.updateLayoutParams<ViewGroup.MarginLayoutParams> {
      topMargin = 0
    }

    presentSenderNameBackground()
  }

  private fun presentSenderNameBackground() {
    val nameWithLabelView = binding.senderNameWithLabel ?: return

    if (shape.isStartingShape && conversationMessage.messageRecord.hasNoBubble(context) && conversationContext.hasWallpaper()) {
      senderDrawable.setCorners(footerCorners)
      senderDrawable.setLocalChatColors(ChatColors.forColor(ChatColors.Id.BuiltIn, themeDelegate.getFooterBubbleColor(conversationMessage)))
      nameWithLabelView.background = senderDrawable
    } else {
      nameWithLabelView.background = null
    }
  }

  private fun presentAlert() {
    val record = conversationMessage.messageRecord
    binding.body.setCompoundDrawablesWithIntrinsicBounds(
      0,
      0,
      if (record.isKeyExchange) R.drawable.symbol_key_24 else 0,
      0
    )

    val alert = binding.alert ?: return

    when {
      record.isFailed -> alert.setFailed()
      record.isRateLimited -> alert.setRateLimited()
      else -> alert.setNone()
    }

    if (conversationContext.hasWallpaper()) {
      alert.setBackgroundResource(R.drawable.wallpaper_message_decoration_background)
    } else {
      alert.background = null
    }
  }

  private fun presentReactions() {
    if (conversationMessage.messageRecord.reactions.isEmpty()) {
      binding.reactions.clear()
    } else {
      binding.reactions.setReactions(conversationMessage.messageRecord.reactions, false)
      binding.reactions.setOnClickListener {
        if (conversationContext.selectedItems.isEmpty()) {
          conversationContext.clickListener
            .onReactionClicked(
              Multiselect.getParts(conversationMessage).asSingle().singlePart,
              conversationMessage.messageRecord.id,
              conversationMessage.messageRecord.isMms
            )
        } else {
          conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
        }
      }
    }
  }

  private fun presentFooterBackground() {
    if (!binding.body.isJumbomoji || !conversationContext.hasWallpaper()) {
      binding.footerBackground.visible = false
      return
    }

    if (!(isForcedFooter() || shape.isEndingShape)) {
      binding.footerBackground.visible = false
      return
    }

    binding.footerBackground.visible = true
    footerDrawable.setCorners(footerCorners)

    if (binding.isIncoming) {
      footerDrawable.setLocalChatColors(ChatColors.forColor(ChatColors.Id.NotSet, themeDelegate.getFooterBubbleColor(conversationMessage)))
    } else {
      footerDrawable.clearLocalChatColors()
    }
  }

  private fun presentDate() {
    if (!shape.isEndingShape && !isForcedFooter()) {
      binding.footerDate.visible = false
      return
    }

    formattedDate = conversationMessage.computedProperties.formattedDate

    binding.footerDate.setOnClickListener(null)
    binding.footerDate.visible = true
    binding.footerDate.setTextColor(footerColor())

    val record = conversationMessage.messageRecord
    binding.footerDate.maxLines = if (record.isFailed) Int.MAX_VALUE else 1
    binding.footerDate.ellipsize = if (record.isFailed) null else TextUtils.TruncateAt.END

    if (record.isFailed) {
      val errorMessage = when {
        record.hasFailedWithNetworkFailures() -> R.string.ConversationItem_error_network_not_delivered
        record.toRecipient.isPushGroup && record.isIdentityMismatchFailure -> R.string.ConversationItem_error_partially_not_delivered
        else -> R.string.ConversationItem_error_not_sent_tap_for_details
      }

      binding.footerDate.setText(errorMessage)
      binding.footerDate.setOnClickListener {
        if (conversationContext.selectedItems.isEmpty()) {
          conversationContext.clickListener.onMessageWithErrorClicked(record)
        } else {
          conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
        }
      }
    } else if (record.isRateLimited) {
      binding.footerDate.setText(R.string.ConversationItem_send_paused)
    } else if (record.isScheduled()) {
      binding.footerDate.text = conversationMessage.computedProperties.formattedDate.value
    } else {
      var dateLabel = conversationMessage.computedProperties.formattedDate.value
      var dateLabelContentDesc = conversationMessage.computedProperties.formattedDate.contentDescValue
      if (conversationContext.displayMode != ConversationItemDisplayMode.Detailed && record is MmsMessageRecord && record.isEditMessage) {
        if (conversationMessage.computedProperties.formattedDate.isNow) {
          dateLabel = getContext().getString(R.string.ConversationItem_edited_now_timestamp_footer)
          dateLabelContentDesc = dateLabel
        } else if (conversationMessage.computedProperties.formattedDate.isRelative) {
          dateLabel = getContext().getString(R.string.ConversationItem_edited_relative_timestamp_footer, dateLabel)
          dateLabelContentDesc = getContext().getString(R.string.ConversationItem_edited_relative_timestamp_footer, dateLabelContentDesc)
        } else {
          dateLabel = getContext().getString(R.string.ConversationItem_edited_absolute_timestamp_footer, dateLabel)
          dateLabelContentDesc = getContext().getString(R.string.ConversationItem_edited_absolute_timestamp_footer, dateLabelContentDesc)
        }

        binding.footerDate.setOnClickListener {
          if (conversationContext.selectedItems.isEmpty()) {
            conversationContext.clickListener.onEditedIndicatorClicked(conversationMessage)
          } else {
            conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
          }
        }
      }

      binding.footerDate.text = dateLabel
      binding.footerDate.contentDescription = dateLabelContentDesc
    }
  }

  private fun presentDeliveryStatus() {
    val deliveryStatus = binding.deliveryStatus ?: return

    if (!shape.isEndingShape && !isForcedFooter()) {
      deliveryStatus.setNone()
      return
    }

    val record = conversationMessage.messageRecord
    val newMessageId = record.buildMessageId()

    deliveryStatus.setTint(footerColor())

    if (messageId == newMessageId && deliveryStatus.isPending && !record.isPending) {
      if (record.toRecipient.isGroup) {
        SignalLocalMetrics.GroupMessageSend.onUiUpdated(record.id)
      } else {
        SignalLocalMetrics.IndividualMessageSend.onUiUpdated(record.id)
      }
    }

    messageId = newMessageId

    if (!record.isOutgoing || record.isFailed || record.isScheduled()) {
      deliveryStatus.setNone()
      return
    }

    val onlyShowSendingStatus = when {
      record.isOutgoing && !record.isRemoteDelete -> false
      record.isRemoteDelete -> true
      else -> false
    }

    if (onlyShowSendingStatus) {
      if (record.isPending) {
        deliveryStatus.setPending()
      } else {
        deliveryStatus.setNone()
      }

      return
    }

    when {
      record.isPending -> deliveryStatus.setPending()
      record.hasReadReceipt() -> deliveryStatus.setRead()
      record.isDelivered -> deliveryStatus.setDelivered()
      else -> deliveryStatus.setSent()
    }
  }

  private fun onBubbleClicked() {
    val messageRecord = conversationMessage.messageRecord

    when {
      conversationContext.selectedItems.isNotEmpty() -> {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }

      messageRecord.isFailed -> {
        conversationContext.clickListener.onMessageWithErrorClicked(messageRecord)
      }

      messageRecord.isRateLimited && SignalStore.rateLimit.needsRecaptcha() -> {
        conversationContext.clickListener.onMessageWithRecaptchaNeededClicked(messageRecord)
      }

      messageRecord.isOutgoing && messageRecord.isIdentityMismatchFailure -> {
        conversationContext.clickListener.onIncomingIdentityMismatchClicked(messageRecord.fromRecipient.id)
      }

      else -> {
        conversationContext.clickListener.onItemClick(getMultiselectPartForLatestTouch())
      }
    }
  }

  override fun disallowSwipe(latestDownX: Float, latestDownY: Float): Boolean {
    return false
  }

  private fun isForcedFooter(): Boolean {
    return conversationMessage.messageRecord.isEditMessage || conversationMessage.messageRecord.expiresIn > 0L || conversationMessage.messageRecord.pinnedUntil > 0 || conversationMessage.messageRecord.isStarred
  }

  private inner class ReactionMeasureListener : V2ConversationItemLayout.OnMeasureListener {
    override fun onPreMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
      if (this@V2ConversationItemTextOnlyViewHolder::conversationMessage.isInitialized) {
        arrangeReactions(View.MeasureSpec.getSize(widthMeasureSpec))
      }
    }

    override fun onPostMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int): Boolean {
      return binding.reactions.setBubbleWidth(binding.bodyWrapper.measuredWidth)
    }
  }

  private inner class PassthroughClickListener : View.OnClickListener, View.OnLongClickListener {
    override fun onClick(v: View?) {
      binding.root.performClick()
    }

    override fun onLongClick(v: View?): Boolean {
      if (binding.body.hasSelection()) {
        return false
      }

      binding.root.performLongClick()
      return true
    }
  }

  override fun onChanged(recipient: Recipient) {
    presentSender()
  }
}
