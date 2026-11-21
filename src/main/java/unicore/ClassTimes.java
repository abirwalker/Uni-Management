package unicore;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class ClassTimes {

    public static final String[] DAYS = {"Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"};
    private static final int CLASS_MINUTES = 75;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    // each slot is {day, time as written, room, start, end}
    public static ArrayList<String[]> parse(String schedule) {
        ArrayList<String[]> slots = new ArrayList<>();
        if (schedule == null || schedule.trim().isEmpty()) {
            return slots;
        }
        for (String part : schedule.split(",")) {
            String slot = part.trim();
            int open = slot.indexOf("(");
            int close = slot.indexOf(")");
            if (slot.length() < 12 || open < 0 || close < open) {
                throw new IllegalArgumentException(slot);
            }
            String day = slot.substring(0, 3);
            if (dayIndex(day) < 0) {
                throw new IllegalArgumentException(slot);
            }
            String time = slot.substring(4, open).trim();
            String room = slot.substring(open + 1, close).trim();

            LocalTime start;
            LocalTime end;
            try {
                if (time.contains("-")) {
                    String[] range = time.split("-");
                    start = LocalTime.parse(range[0].trim(), TIME);
                    end = LocalTime.parse(range[1].trim(), TIME);
                } else {
                    start = LocalTime.parse(time, TIME);
                    end = start.plusMinutes(CLASS_MINUTES);
                }
            } catch (Exception e) {
                throw new IllegalArgumentException(slot);
            }
            slots.add(new String[] {day, time, room, start.toString(), end.toString()});
        }
        return slots;
    }

    public static int dayIndex(String day) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equals(day)) {
                return i;
            }
        }
        return -1;
    }
}
