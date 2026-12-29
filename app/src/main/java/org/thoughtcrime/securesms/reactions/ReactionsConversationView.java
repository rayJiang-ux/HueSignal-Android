package org.thoughtcrime.securesms.reactions;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;


import org.signal.core.models.recipients.RecipientId;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.components.emoji.EmojiImageView;
import org.signal.emoji.EmojiUtil;
import org.thoughtcrime.securesms.conversation.colors.HueColors;
import org.thoughtcrime.securesms.database.model.ReactionRecord;
import org.thoughtcrime.securesms.recipients.Recipient;
import org.signal.core.ui.util.ViewUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReactionsConversationView extends LinearLayout {

  // Hue: the boxes sit beside the message, with the same space between all of them
  private final int gap = getResources().getDimensionPixelSize(R.dimen.hue_message_box_gap);

  private boolean              outgoing;
  private List<ReactionRecord> records;
  private int                  bubbleWidth;
  private boolean              isSettingBubbleWidth;

  public ReactionsConversationView(Context context) {
    super(context);
    init(null);
  }

  public ReactionsConversationView(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    init(attrs);
  }

  private void init(@Nullable AttributeSet attrs) {
    records = new ArrayList<>();

    if (attrs != null) {
      TypedArray typedArray = getContext().getTheme().obtainStyledAttributes(attrs, R.styleable.ReactionsConversationView, 0, 0);
      outgoing = typedArray.getBoolean(R.styleable.ReactionsConversationView_rcv_outgoing, false);
    }
  }

  public void clear() {
    this.records.clear();
    this.bubbleWidth = 0;
    removeAllViews();
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    if (w != oldw && !isSettingBubbleWidth) {
      int bubbleWidth = this.bubbleWidth;
      this.bubbleWidth = -1;

      setBubbleWidth(bubbleWidth);
    }
  }

  public boolean setBubbleWidth(int bubbleWidth) {
    if (bubbleWidth == this.bubbleWidth || getChildCount() == 0) {
      return false;
    }

    isSettingBubbleWidth = true;
    try {
      this.bubbleWidth = bubbleWidth;

      for (int i = 0; i < getChildCount(); i++) {
        View pill = getChildAt(i);
        pill.setVisibility(bubbleWidth == 0 ? INVISIBLE : VISIBLE);
      }

      if (outgoing) {
        setEndMargin(gap);
      } else {
        setStartMargin(gap);
      }

      if (!isInLayout()) {
        requestLayout();
      }

      return true;
    } finally {
      isSettingBubbleWidth = false;
    }
  }

  /** Hue: the space that the message has to leave for the reactions. */
  public int getWidthBesideMessage() {
    if (getChildCount() == 0) {
      return 0;
    }

    measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    return getMeasuredWidth() + gap;
  }

  /**
   * @param stacked Hue: whether several reactions go below each other, which keeps more space for the message.
   */
  public boolean setReactions(@NonNull List<ReactionRecord> records, boolean stacked) {
    int orientation = stacked ? VERTICAL : HORIZONTAL;
    if (getOrientation() != orientation) {
      setOrientation(orientation);
      this.records.clear();
    }

    if (records.equals(this.records)) {
      return false;
    }

    bubbleWidth = -1;
    this.records.clear();
    this.records.addAll(records);

    List<Reaction> reactions = buildSortedReactionsList(records);

    removeAllViews();

    for (Reaction reaction : reactions) {
      View pill = buildPill(getContext(), this, reaction);
      if (getChildCount() > 0) {
        MarginLayoutParams params = (MarginLayoutParams) pill.getLayoutParams();
        if (stacked) {
          params.topMargin = gap;
        } else {
          params.setMarginStart(gap);
        }
      }
      addView(pill);
    }

    return true;
  }

  /** Hue: the colour of the boxes, or null for the standard one. Call it after setReactions. */
  public void setHueBoxColor(@Nullable @ColorInt Integer color) {
    for (int i = 0; i < getChildCount(); i++) {
      View pill = getChildAt(i);

      // The standard colour is see-through, so this replaces it. A tint would be see-through too.
      GradientDrawable background = (GradientDrawable) ContextCompat.getDrawable(getContext(), R.drawable.reaction_pill_background).mutate();
      if (color != null) {
        background.setColor(color);
      }
      pill.setBackground(background);

      TextView countView = pill.findViewById(R.id.reactions_pill_count);
      countView.setTextColor(color != null ? HueColors.onColor(color) : ContextCompat.getColor(getContext(), R.color.reactions_pill_text_color));
    }
  }

  private static @NonNull List<Reaction> buildSortedReactionsList(@NonNull List<ReactionRecord> records) {
    Map<String, Reaction> counters = new LinkedHashMap<>();
    RecipientId           selfId   = Recipient.self().getId();

    for (ReactionRecord record : records) {
      String   baseEmoji = EmojiUtil.getCanonicalRepresentation(record.getEmoji());
      Reaction info      = counters.get(baseEmoji);

      if (info == null) {
        info = new Reaction(baseEmoji, record.getEmoji(), 1, record.getDateReceived(), selfId.equals(record.getAuthor()));
      } else {
        info.update(record.getEmoji(), record.getDateReceived(), selfId.equals(record.getAuthor()));
      }

      counters.put(baseEmoji, info);
    }

    List<Reaction> reactions = new ArrayList<>(counters.values());

    Collections.sort(reactions, Collections.reverseOrder());

    if (reactions.size() > 3) {
      List<Reaction> shortened = new ArrayList<>(3);
      shortened.add(reactions.get(0));
      shortened.add(reactions.get(1));
      shortened.add(reactions.stream().skip(2).reduce(new Reaction(null, null, 0, 0, false), Reaction::merge));

      return shortened;
    } else {
      return reactions;
    }
  }

  private void setStartMargin(int margin) {
    if (ViewUtil.isLtr(this)) {
      getMarginLayoutParams().leftMargin = margin;
    } else {
      getMarginLayoutParams().rightMargin = margin;
    }
  }

  private void setEndMargin(int margin) {
    if (ViewUtil.isLtr(this)) {
      getMarginLayoutParams().rightMargin = margin;
    } else {
      getMarginLayoutParams().leftMargin = margin;
    }
  }

  private @NonNull MarginLayoutParams getMarginLayoutParams() {
    return (MarginLayoutParams) getLayoutParams();
  }

  private static View buildPill(@NonNull Context context, @NonNull ViewGroup parent, @NonNull Reaction reaction) {
    View           root      = LayoutInflater.from(context).inflate(R.layout.reactions_pill, parent, false);
    EmojiImageView emojiView = root.findViewById(R.id.reactions_pill_emoji);
    TextView       countView = root.findViewById(R.id.reactions_pill_count);
    View           spacer    = root.findViewById(R.id.reactions_pill_spacer);

    if (reaction.displayEmoji != null) {
      emojiView.setImageEmoji(reaction.displayEmoji);

      if (reaction.count > 1) {
        countView.setText(String.valueOf(reaction.count));
      } else {
        countView.setVisibility(GONE);
        spacer.setVisibility(GONE);
      }
    } else {
      emojiView.setVisibility(GONE);
      spacer.setVisibility(GONE);
      countView.setText(context.getString(R.string.ReactionsConversationView_plus, reaction.count));
    }

    // Hue: your own reactions look like everyone else's, see setHueBoxColor

    return root;
  }

  private static class Reaction implements Comparable<Reaction> {
    private String  baseEmoji;
    private String  displayEmoji;
    private int     count;
    private long    lastSeen;
    private boolean userWasSender;

    Reaction(@Nullable String baseEmoji, @Nullable String displayEmoji, int count, long lastSeen, boolean userWasSender) {
      this.baseEmoji     = baseEmoji;
      this.displayEmoji  = displayEmoji;
      this.count         = count;
      this.lastSeen      = lastSeen;
      this.userWasSender = userWasSender;
    }

    void update(@NonNull String displayEmoji, long lastSeen, boolean userWasSender) {
      if (!this.userWasSender) {
        if (userWasSender || lastSeen > this.lastSeen) {
          this.displayEmoji = displayEmoji;
        }
      }

      this.count         = this.count + 1;
      this.lastSeen      = Math.max(this.lastSeen, lastSeen);
      this.userWasSender = this.userWasSender || userWasSender;
    }

    @NonNull Reaction merge(@NonNull Reaction other) {
      this.count         = this.count + other.count;
      this.lastSeen      = Math.max(this.lastSeen, other.lastSeen);
      this.userWasSender = this.userWasSender || other.userWasSender;
      return this;
    }

    @Override
    public int compareTo(Reaction rhs) {
      Reaction lhs = this;

      if (lhs.count != rhs.count) {
        return Integer.compare(lhs.count, rhs.count);
      }

      return Long.compare(lhs.lastSeen, rhs.lastSeen);
    }
  }
}
