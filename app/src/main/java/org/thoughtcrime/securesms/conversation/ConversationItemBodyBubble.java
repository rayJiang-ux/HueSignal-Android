package org.thoughtcrime.securesms.conversation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thoughtcrime.securesms.components.Outliner;
import org.thoughtcrime.securesms.util.Projection;
import org.signal.core.util.Util;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ConversationItemBodyBubble extends LinearLayout {

  @Nullable private List<Outliner>        outliners = Collections.emptyList();
  @Nullable private OnSizeChangedListener sizeChangedListener;

  private ClipProjectionDrawable clipProjectionDrawable;
  private Projection             quoteViewProjection;

  @Nullable private View huePhoto;
  private           int  hueGap;

  private final BodyBubbleLayoutTransition bodyBubbleLayoutTransition = new BodyBubbleLayoutTransition();

  public ConversationItemBodyBubble(Context context) {
    super(context);
    init();
  }

  public ConversationItemBodyBubble(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  public ConversationItemBodyBubble(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);
    init();
  }

  private void init() {
    setLayoutTransition(bodyBubbleLayoutTransition);
  }

  /**
   * Hue: puts what comes after the photo beside it instead of below it. What comes before it stays above both.
   *
   * @param photo The photo, or null for the usual layout.
   */
  public void setPhotoBesideText(@Nullable View photo, int gap) {
    if (huePhoto != photo || hueGap != gap) {
      huePhoto = photo;
      hueGap   = gap;
      requestLayout();
    }
  }

  private boolean isPhotoBesideText() {
    return huePhoto != null && huePhoto.getVisibility() != GONE && indexOfChild(huePhoto) >= 0;
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    if (!isPhotoBesideText()) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      return;
    }

    int photoIndex  = indexOfChild(huePhoto);
    int unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
    huePhoto.measure(unspecified, unspecified);

    int photoWidth      = huePhoto.getMeasuredWidth();
    int availableColumn = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED ? photoWidth
                                                                                           : Math.max(0, MeasureSpec.getSize(widthMeasureSpec) - photoWidth - hueGap);

    int columnWidth = 0;
    for (int i = photoIndex + 1; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() != GONE) {
        int margins = horizontalMargins(child);
        child.measure(MeasureSpec.makeMeasureSpec(Math.max(0, availableColumn - margins), MeasureSpec.AT_MOST), unspecified);
        columnWidth = Math.max(columnWidth, child.getMeasuredWidth() + margins);
      }
    }
    columnWidth = Math.min(columnWidth, availableColumn);

    int width        = photoWidth + hueGap + columnWidth;
    int headerHeight = 0;
    int columnHeight = 0;
    for (int i = 0; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() == GONE || i == photoIndex) {
        continue;
      }

      LayoutParams params = (LayoutParams) child.getLayoutParams();
      if (i < photoIndex) {
        child.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width - horizontalMargins(child)), MeasureSpec.EXACTLY), unspecified);
        headerHeight += params.topMargin + child.getMeasuredHeight() + params.bottomMargin;
      } else {
        if (params.gravity != Gravity.END) {
          child.measure(MeasureSpec.makeMeasureSpec(Math.max(0, columnWidth - horizontalMargins(child)), MeasureSpec.EXACTLY), unspecified);
        }
        columnHeight += params.topMargin + child.getMeasuredHeight() + params.bottomMargin;
      }
    }

    int photoTop = headerHeight + ((LayoutParams) huePhoto.getLayoutParams()).topMargin;
    setMeasuredDimension(width, photoTop + Math.max(huePhoto.getMeasuredHeight(), columnHeight));
  }

  @Override
  protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
    if (!isPhotoBesideText()) {
      super.onLayout(changed, left, top, right, bottom);
      return;
    }

    int photoIndex  = indexOfChild(huePhoto);
    int width       = right - left;
    int columnStart = huePhoto.getMeasuredWidth() + hueGap;
    int y           = 0;

    for (int i = 0; i < photoIndex; i++) {
      View child = getChildAt(i);
      if (child.getVisibility() != GONE) {
        LayoutParams params = (LayoutParams) child.getLayoutParams();
        y += params.topMargin;
        layoutFromStart(child, params.getMarginStart(), y, width);
        y += child.getMeasuredHeight() + params.bottomMargin;
      }
    }

    y += ((LayoutParams) huePhoto.getLayoutParams()).topMargin;
    layoutFromStart(huePhoto, 0, y, width);

    for (int i = photoIndex + 1; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() != GONE) {
        LayoutParams params = (LayoutParams) child.getLayoutParams();
        y += params.topMargin;
        if (params.gravity == Gravity.END) {
          // The time goes in the bottom corner
          int childTop = Math.max(y, bottom - top - params.bottomMargin - child.getMeasuredHeight());
          layoutFromStart(child, width - params.getMarginEnd() - child.getMeasuredWidth(), childTop, width);
        } else {
          layoutFromStart(child, columnStart + params.getMarginStart(), y, width);
        }
        y += child.getMeasuredHeight() + params.bottomMargin;
      }
    }
  }

  private void layoutFromStart(@NonNull View child, int start, int top, int width) {
    int left = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? width - start - child.getMeasuredWidth() : start;
    child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
  }

  private static int horizontalMargins(@NonNull View child) {
    LayoutParams params = (LayoutParams) child.getLayoutParams();
    return params.leftMargin + params.rightMargin;
  }

  public void setParentScrolling(boolean isParentScrolling) {
    if (isParentScrolling) {
      setLayoutTransition(null);
    } else {
      setLayoutTransition(bodyBubbleLayoutTransition);
    }
  }

  public void setOutliners(@NonNull List<Outliner> outliners) {
    this.outliners = outliners;
  }

  public void setOnSizeChangedListener(@Nullable OnSizeChangedListener listener) {
    this.sizeChangedListener = listener;
  }

  @Override
  public void setBackground(Drawable background) {
    clipProjectionDrawable = new ClipProjectionDrawable(background);

    clipProjectionDrawable.setProjections(getProjections());
    super.setBackground(clipProjectionDrawable);
  }

  public void setQuoteViewProjection(@Nullable Projection quoteViewProjection) {
    if (this.quoteViewProjection != null) {
      this.quoteViewProjection.release();
    }

    this.quoteViewProjection = quoteViewProjection;
    clipProjectionDrawable.setProjections(getProjections());
  }

  public @NonNull Set<Projection> getProjections() {
    return Stream.of(quoteViewProjection)
                 .filter(Objects::nonNull)
                 .collect(Collectors.toSet());
  }

  @Override
  public void onDrawForeground(Canvas canvas) {
    super.onDrawForeground(canvas);

    if (Util.isEmpty(outliners)) return;

    for (Outliner outliner : outliners) {
      outliner.draw(canvas, 0, getMeasuredWidth(), getMeasuredHeight(), 0);
    }
  }

  @Override
  protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
    if (sizeChangedListener != null) {
      post(() -> {
        if (sizeChangedListener != null) {
          sizeChangedListener.onSizeChanged(width, height);
        }
      });
    }
  }

  public interface OnSizeChangedListener {
    void onSizeChanged(int width, int height);
  }
}

