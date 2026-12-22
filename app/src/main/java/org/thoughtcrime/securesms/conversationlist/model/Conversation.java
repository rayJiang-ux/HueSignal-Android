package org.thoughtcrime.securesms.conversationlist.model;

import androidx.annotation.NonNull;

import org.thoughtcrime.securesms.database.model.ThreadWithRecipient;

public class Conversation {
  private final ThreadWithRecipient threadRecord;
  private final Type                type;
  private final int                 hueBlock;

  public Conversation(@NonNull ThreadWithRecipient threadRecord) {
    this(threadRecord, 0);
  }

  /**
   * @param hueBlock Hue: 1 or 2 if this is one of the colour blocks at the top of the chat list, otherwise 0.
   */
  public Conversation(@NonNull ThreadWithRecipient threadRecord, int hueBlock) {
    this.threadRecord = threadRecord;
    this.hueBlock     = hueBlock;
    if (this.threadRecord.getThreadId() < 0) {
      type = Type.valueOf(this.threadRecord.getBody());
    } else {
      type = Type.THREAD;
    }
  }

  public @NonNull ThreadWithRecipient getThreadRecord() {
    return threadRecord;
  }

  public int getHueBlock() {
    return hueBlock;
  }

  public @NonNull Type getType() {
    return type;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    Conversation that = (Conversation) o;
    return hueBlock == that.hueBlock && threadRecord.equals(that.threadRecord);
  }

  @Override
  public int hashCode() {
    return 31 * threadRecord.hashCode() + hueBlock;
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
