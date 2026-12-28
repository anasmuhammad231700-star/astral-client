package com.astralclient.chat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * v1.5 Better Chat: the plain-text log of the messages shown in chat (same file on 1.8.9 / 1.21.11 / 26.4, Java 8).
 * Fed from the chat add-message hook after Astral's own edits (but before the timestamp prefix); used by chat search
 * and copy. Read-only with respect to the game: nothing here touches what is sent or how messages are signed.
 */
public final class ChatLog {
   public static final class Entry {
      public final long time;
      public final String text;
      public int count = 1;

      Entry(long time, String text) {
         this.time = time;
         this.text = text;
      }
   }

   private static final ArrayDeque<Entry> LOG = new ArrayDeque<Entry>();
   private static int limit = 100;

   private ChatLog() {
   }

   public static synchronized void setLimit(int max) {
      limit = Math.max(50, max);
      trim();
   }

   public static synchronized void add(String plain) {
      if (plain == null) {
         return;
      }
      String s = strip(plain).trim();
      if (s.isEmpty()) {
         return;
      }
      LOG.addFirst(new Entry(System.currentTimeMillis(), s));
      trim();
   }

   /** a repeated message was compacted into the previous line: count it instead of adding a new entry */
   public static synchronized void bumpLast() {
      Entry e = LOG.peekFirst();
      if (e != null) {
         e.count++;
      }
   }

   public static synchronized void clear() {
      LOG.clear();
   }

   public static synchronized int size() {
      return LOG.size();
   }

   public static synchronized String latest() {
      Entry e = LOG.peekFirst();
      return e == null ? null : e.text;
   }

   /** newest first; an empty query returns the most recent messages */
   public static synchronized List<Entry> search(String query, int max) {
      List<Entry> out = new ArrayList<Entry>();
      String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
      for (Iterator<Entry> it = LOG.iterator(); it.hasNext() && out.size() < max;) {
         Entry e = it.next();
         if (q.isEmpty() || e.text.toLowerCase(Locale.ROOT).contains(q)) {
            out.add(e);
         }
      }
      return out;
   }

   public static synchronized int count(String query) {
      String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
      if (q.isEmpty()) {
         return LOG.size();
      }
      int n = 0;
      for (Entry e : LOG) {
         if (e.text.toLowerCase(Locale.ROOT).contains(q)) {
            n++;
         }
      }
      return n;
   }

   /** removes legacy section-sign formatting codes */
   public static String strip(String s) {
      StringBuilder b = new StringBuilder(s.length());
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == '\u00a7' && i + 1 < s.length()) {
            i++;
            continue;
         }
         b.append(c);
      }
      return b.toString();
   }

   /** true when name appears as a whole word (letters, digits and _ around it are not part of it) */
   public static boolean mentions(String text, String name) {
      if (name == null || name.length() < 3 || text == null) {
         return false;
      }
      return indexOfWord(text.toLowerCase(Locale.ROOT), name.toLowerCase(Locale.ROOT), 0) >= 0;
   }

   /** index of the next whole-word occurrence of lowerName in lowerText at or after from, or -1 */
   public static int indexOfWord(String lowerText, String lowerName, int from) {
      if (lowerName.isEmpty()) {
         return -1;
      }
      int i = lowerText.indexOf(lowerName, from);
      while (i >= 0) {
         boolean l = i == 0 || !word(lowerText.charAt(i - 1));
         int j = i + lowerName.length();
         boolean r = j >= lowerText.length() || !word(lowerText.charAt(j));
         if (l && r) {
            return i;
         }
         i = lowerText.indexOf(lowerName, i + 1);
      }
      return -1;
   }

   /**
    * true when the message looks like one the player sent: the name is the sender ("&lt;name&gt; ..." or
    * "[rank] name: ..."), so it is neither highlighted nor pinged.
    */
   public static boolean fromSelf(String text, String name) {
      if (name == null || text == null) {
         return false;
      }
      String t = text.toLowerCase(Locale.ROOT);
      String n = name.toLowerCase(Locale.ROOT);
      if (t.startsWith("<" + n + ">")) {
         return true;
      }
      int colon = t.indexOf(": ");
      if (colon > 0 && colon <= 48) {
         String head = t.substring(0, colon);
         return mentions(head, n) && head.endsWith(n);
      }
      return false;
   }

   private static boolean word(char c) {
      return Character.isLetterOrDigit(c) || c == '_';
   }

   private static void trim() {
      while (LOG.size() > limit) {
         LOG.removeLast();
      }
   }
}
