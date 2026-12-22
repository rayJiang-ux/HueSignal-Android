package org.thoughtcrime.securesms.conversationlist.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thoughtcrime.securesms.conversationlist.HueBox;
import org.thoughtcrime.securesms.database.model.ThreadWithRecipient;

import java.util.Objects;

public class Conversation {
  private final ThreadWithRecipient threadRecord;
  private final Type                type;
  private final HueBox              hueBox;

  public Conversation(@NonNull ThreadWithRecipient threadRecord) {
    this(threadRecord, null);
  }

  /**
   * @param hueBox Hue: the chat's box at the top of the chat list, or null for an ordinary row.
   */
  public Conversation(@NonNull ThreadWithRecipient threadRecord, @Nullable HueBox hueBox) {
    this.threadRecord = threadRecord;
    this.hueBox       = hueBox;
    if (this.threadRecord.getThreadId() < 0) {
      type = Type.valueOf(this.threadRecord.getBody());
    } else {
      type = Type.THREAD;
    }
  }

  public @NonNull ThreadWithRecipient getThreadRecord() {
    return threadRecord;
  }

  public @Nullable HueBox getHueBox() {
    return hueBox;
  }

  public @NonNull Type getType() {
    return type;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    Conversation that = (Conversation) o;
    return Objects.equals(hueBox, that.hueBox) && threadRecord.equals(that.threadRecord);
  }

  @Override
  public int hashCode() {
    return 31 * threadRecord.hashCode() + Objects.hashCode(hueBox);
  }

  public enum Type {
    THREAD,
    PINNED_HEADER,
    UNPINNED_HEADER,
    ARCHIVED_FOOTER,
    CONVERSATION_FILTER_FOOTER,
    CONVERSATION_FILTER_EMPTY,
    CHAT_FOLDER_EMPTY,
    ARCHIVED_EMPTY,
    EMPTY,
  }
}
