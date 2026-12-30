package org.thoughtcrime.securesms.conversation;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import androidx.core.widget.ImageViewCompat;
import com.bumptech.glide.RequestManager;

import org.signal.core.util.ContextUtil;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.avatar.view.AvatarView;
import org.thoughtcrime.securesms.badges.BadgeImageView;
import org.thoughtcrime.securesms.database.model.StoryViewState;
import org.thoughtcrime.securesms.recipients.Recipient;
import org.signal.core.util.DrawableUtil;
import org.signal.core.ui.util.ExpirationUtil;
import org.signal.core.ui.util.ViewUtil;

public class ConversationTitleView extends ConstraintLayout {

  private static final String STATE_ROOT = "root";
  private static final String STATE_IS_SELF = "is_self";

  private AvatarView      avatar;
  private BadgeImageView  badge;
  private TextView        title;
  private TextView        subtitle;
  private ImageView       verified;
  private View            subtitleContainer;
  private TextView        verifiedSubtitle;
  private boolean         isOfficial;
  private View            expirationBadgeContainer;
  private TextView        expirationBadgeTime;
  private boolean         isSelf;
  private @ColorInt int   tint;

  public ConversationTitleView(Context context) {
    this(context, null);
  }

  public ConversationTitleView(Context context, AttributeSet attrs) {
    super(context, attrs);
  }

  @Override
  public void onFinishInflate() {
    super.onFinishInflate();

    this.title                    = findViewById(R.id.title);
    this.badge                    = findViewById(R.id.badge);
    this.subtitle                 = findViewById(R.id.subtitle);
    this.verified                 = findViewById(R.id.verified_indicator);
    this.subtitleContainer        = findViewById(R.id.subtitle_container);
    this.verifiedSubtitle         = findViewById(R.id.verified_subtitle);
    this.avatar                   = findViewById(R.id.contact_photo_image);
    this.expirationBadgeContainer = findViewById(R.id.expiration_badge_container);
    this.expirationBadgeTime      = findViewById(R.id.expiration_badge);
    this.tint                     = ContextCompat.getColor(getContext(), org.signal.core.ui.R.color.signal_colorOnSurface);

    ViewUtil.setTextViewGravityStart(this.title, getContext());
    ViewUtil.setTextViewGravityStart(this.subtitle, getContext());
    limitTextToBox();
  }

  /**
   * Hue: the box behind the title is too low for two lines in the phone's largest font sizes. Once they fill it they stop
   * growing with that setting, instead of being cut off.
   */
  private void limitTextToBox() {
    int boxHeight  = getResources().getDimensionPixelSize(R.dimen.hue_conversation_toolbar_height) -
                     getResources().getDimensionPixelSize(R.dimen.hue_conversation_toolbar_box_inset) * 2;
    int textHeight = getLineHeight(title) + Math.max(getLineHeight(subtitle), Math.max(getLineHeight(verifiedSubtitle), getLineHeight(expirationBadgeTime)));

    if (textHeight > boxHeight) {
      float scale = (float) boxHeight / textHeight;

      for (TextView view : new TextView[] { title, subtitle, verifiedSubtitle, expirationBadgeTime }) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, view.getTextSize() * scale);
      }
    }
  }

  private static int getLineHeight(@NonNull TextView view) {
    Paint.FontMetricsInt metrics = view.getPaint().getFontMetricsInt();
    return view.getIncludeFontPadding() ? metrics.bottom - metrics.top : metrics.descent - metrics.ascent;
  }

  @Override
  protected @NonNull Parcelable onSaveInstanceState() {
    Bundle bundle = new Bundle();

    bundle.putParcelable(STATE_ROOT, super.onSaveInstanceState());
    bundle.putBoolean(STATE_IS_SELF, isSelf);

    return bundle;
  }

  @Override
  protected void onRestoreInstanceState(Parcelable state) {
    if (state instanceof Bundle) {
      Parcelable rootState = ((Bundle) state).getParcelable(STATE_ROOT);
      super.onRestoreInstanceState(rootState);

      isSelf = ((Bundle) state).getBoolean(STATE_IS_SELF, false);
    } else {
      super.onRestoreInstanceState(state);
    }
  }

  /**
   * Hue: colours everything on the title so that it reads against the chat's colour.
   */
  public void setTint(@ColorInt int tint) {
    this.tint = tint;

    title.setTextColor(tint);
    subtitle.setTextColor(tint);
    verifiedSubtitle.setTextColor(tint);
    expirationBadgeTime.setTextColor(tint);
    ImageViewCompat.setImageTintList(verified, ColorStateList.valueOf(tint));

    if (expirationBadgeContainer instanceof ViewGroup) {
      ViewGroup container = (ViewGroup) expirationBadgeContainer;
      for (int i = 0; i < container.getChildCount(); i++) {
        if (container.getChildAt(i) instanceof ImageView) {
          ImageViewCompat.setImageTintList((ImageView) container.getChildAt(i), ColorStateList.valueOf(tint));
        }
      }
    }

    for (Drawable drawable : title.getCompoundDrawablesRelative()) {
      if (drawable != null && !isOfficial) {
        drawable.mutate().setTint(tint);
      }
    }
  }

  public void showExpiring(@NonNull Recipient recipient) {
    isSelf = recipient.isSelf();

    expirationBadgeTime.setText(ExpirationUtil.getExpirationAbbreviatedDisplayValue(getContext(), recipient.getExpiresInSeconds()));
    expirationBadgeTime.setContentDescription(ExpirationUtil.getExpirationDisplayValue(getContext(), recipient.getExpiresInSeconds()));
    expirationBadgeContainer.setVisibility(View.VISIBLE);
    updateSubtitleVisibility();
  }

  public void clearExpiring() {
    expirationBadgeContainer.setVisibility(View.GONE);
    updateSubtitleVisibility();
  }

  public void setTitle(@NonNull RequestManager requestManager, @Nullable Recipient recipient) {
    isSelf     = recipient != null && recipient.isSelf();
    isOfficial = recipient != null && recipient.getShowVerified();

    this.subtitleContainer.setVisibility(View.VISIBLE);

    if   (recipient == null) setComposeTitle();
    else                     setRecipientTitle(recipient);

    Drawable startDrawable = null;
    Drawable endDrawable   = null;

    if (recipient != null && recipient.isBlocked()) {
      startDrawable = ContextUtil.requireDrawable(getContext(), R.drawable.symbol_block_16);
      startDrawable.setBounds(0, 0, ViewUtil.dpToPx(18), ViewUtil.dpToPx(18));
    } else if (recipient != null && recipient.isMuted() && !recipient.isReleaseNotes()) {
      startDrawable = ContextUtil.requireDrawable(getContext(), R.drawable.ic_bell_disabled_16);
      startDrawable.setBounds(0, 0, ViewUtil.dpToPx(18), ViewUtil.dpToPx(18));
    }

    if (recipient != null && recipient.isSystemContact() && !recipient.isSelf()) {
      endDrawable = ContextCompat.getDrawable(getContext(), R.drawable.ic_profile_circle_outline_16);
    }

    if (startDrawable != null) {
      startDrawable = DrawableUtil.tint(startDrawable, tint);
    }

    if (endDrawable != null) {
      endDrawable = DrawableUtil.tint(endDrawable, tint);
    }

    if (recipient != null && recipient.getShowVerified()) {
      endDrawable = ContextUtil.requireDrawable(getContext(), R.drawable.ic_official_24);
    }

    title.setCompoundDrawablesRelativeWithIntrinsicBounds(startDrawable, null, endDrawable, null);

    if (recipient != null) {
      this.avatar.displayChatAvatar(requestManager, recipient, false, true);
    }

    if (recipient == null || recipient.isSelf()) {
      badge.setBadgeFromRecipient(null);
    } else {
      badge.setBadgeFromRecipient(recipient);
    }

    updateVerifiedSubtitleVisibility();
  }

  public void setStoryRingFromState(@NonNull StoryViewState storyViewState) {
    avatar.setStoryRingFromState(storyViewState);
  }

  public void setOnStoryRingClickListener(@NonNull OnClickListener onStoryRingClickListener) {
    avatar.setOnClickListener(v -> {
      if (avatar.hasStory()) {
        onStoryRingClickListener.onClick(v);
      } else {
        performClick();
      }
    });
  }

  public void setVerified(boolean verified) {
    this.verified.setVisibility(verified ? View.VISIBLE : View.GONE);

    updateVerifiedSubtitleVisibility();
  }

  public void setGroupRecipientSubtitle(@Nullable String members) {
    this.subtitle.setText(members);
    updateSubtitleVisibility();
  }

  private void setComposeTitle() {
    this.title.setText(R.string.ConversationActivity_compose_message);
    this.subtitle.setText(null);
    updateSubtitleVisibility();
  }

  private void setRecipientTitle(@NonNull Recipient recipient) {
    if      (recipient.isGroup())        setGroupRecipientTitle(recipient);
    else if (recipient.isSelf())         setSelfTitle();
    else if (recipient.isReleaseNotes()) setReleaseNotesTitle(recipient);
    else                                 setIndividualRecipientTitle(recipient);
  }

  private void setGroupRecipientTitle(@NonNull Recipient recipient) {
    this.title.setText(recipient.getDisplayName(getContext()));
  }

  private void setSelfTitle() {
    this.title.setText(R.string.note_to_self);
    this.subtitle.setText(R.string.ConversationFragment_official_chat);
    updateSubtitleVisibility();
  }

  private void setReleaseNotesTitle(@NonNull Recipient recipient) {
    final String displayName = recipient.getDisplayName(getContext());
    this.title.setText(displayName);
    this.subtitle.setText(R.string.ConversationFragment_official_chat);
    updateSubtitleVisibility();
  }

  private void setIndividualRecipientTitle(@NonNull Recipient recipient) {
    final String displayName = recipient.getDisplayName(getContext());
    this.title.setText(displayName);
    this.subtitle.setText(null);
    updateSubtitleVisibility();
  }

  private void updateVerifiedSubtitleVisibility() {
    verifiedSubtitle.setVisibility(!isSelf && subtitle.getVisibility() != VISIBLE && verified.getVisibility() == VISIBLE ? VISIBLE : GONE);
  }

  private void updateSubtitleVisibility() {
    subtitle.setVisibility(expirationBadgeContainer.getVisibility() != VISIBLE && !TextUtils.isEmpty(subtitle.getText()) ? VISIBLE : GONE);
    updateVerifiedSubtitleVisibility();
  }
}
