package org.chargajoe.chajajwo;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.json.JSONObject;

/** Local estimates between consecutive classes with known campus locations. */
final class QuestRoute {
    private static final double METERS_PER_MINUTE = 60;
    private static final double MAX_ROUTE_OFFSET = 150;
    private static final int RESERVED_MINUTES = 10;

    final JSONObject from;
    final JSONObject to;
    final ZonedDateTime departure;
    final int availableMinutes;

    private QuestRoute(JSONObject from, JSONObject to, ZonedDateTime departure, int minutes) {
        this.from = from;
        this.to = to;
        this.departure = departure;
        availableMinutes = minutes;
    }

    static QuestRoute next(List<JSONObject> classes, BuildingCatalog catalog, ZonedDateTime now) {
        List<JSONObject> ordered = new ArrayList<>(classes);
        ordered.removeIf(row -> !CampusPlanner.validClass(row));
        ordered.sort(Comparator.comparingInt(row -> row.optInt("startMinute")));
        for (int day = 0; day <= 7; day++) {
            ZonedDateTime date = now.plusDays(day);
            ZonedDateTime start = date.toLocalDate().atStartOfDay(date.getZone());
            int minute = day == 0 ? now.getHour() * 60 + now.getMinute() : 0;
            JSONObject previous = null;
            for (JSONObject row : ordered) {
                if (row.optInt("weekday") != CampusPlanner.weekday(date)) continue;
                if (previous != null) {
                    int departure = Math.max(minute, previous.optInt("endMinute"));
                    int minutes = row.optInt("startMinute") - departure;
                    JSONObject from = building(catalog, previous);
                    JSONObject to = building(catalog, row);
                    if (from != null && to != null && minutes >= RESERVED_MINUTES + distance(from, to) / METERS_PER_MINUTE) {
                        return new QuestRoute(from, to, start.plusMinutes(departure), minutes);
                    }
                }
                previous = row;
            }
        }
        return null;
    }

    private static JSONObject building(BuildingCatalog catalog, JSONObject lesson) {
        String number = lesson.optString("buildingNumber").trim().replaceFirst("동$", "");
        if (number.isEmpty()) return null;
        for (JSONObject b : catalog.all()) {
            if (number.equals(b.optString("number")) && BuildingCatalog.validCoordinate(b.optDouble("latitude"), b.optDouble("longitude"))) return b;
        }
        return null;
    }

    static final class Match {
        final JSONObject quest;
        final int offsetMeters;
        final int extraMeters;

        Match(JSONObject quest, double offset, double extra) {
            this.quest = quest;
            offsetMeters = (int) Math.round(offset);
            extraMeters = (int) Math.round(extra);
        }
    }

    List<Match> matches(List<JSONObject> quests) {
        List<Match> result = new ArrayList<>();
        double direct = distance(from, to);
        for (JSONObject quest : quests) {
            if (!QuestStore.recommendable(quest)) continue;
            double offset = offset(quest);
            if (offset > MAX_ROUTE_OFFSET) continue;
            double via = distance(from, quest) + distance(quest, to);
            if (via / METERS_PER_MINUTE + RESERVED_MINUTES <= availableMinutes) {
                result.add(new Match(quest, offset, Math.max(0, via - direct)));
            }
        }
        result.sort(Comparator.comparingInt((Match match) -> match.extraMeters)
                .thenComparingInt(match -> match.offsetMeters)
                .thenComparing(match -> match.quest.optString("id")));
        return result;
    }

    private double offset(JSONObject quest) {
        double[] endpoint = vector(from, to);
        double[] point = vector(from, quest);
        double lengthSquared = endpoint[0] * endpoint[0] + endpoint[1] * endpoint[1];
        double fraction = lengthSquared == 0 ? 0 : (point[0] * endpoint[0] + point[1] * endpoint[1]) / lengthSquared;
        fraction = Math.max(0, Math.min(1, fraction));
        return Math.hypot(point[0] - fraction * endpoint[0], point[1] - fraction * endpoint[1]);
    }

    private static double distance(JSONObject from, JSONObject to) {
        double[] delta = vector(from, to);
        return Math.hypot(delta[0], delta[1]);
    }

    private static double[] vector(JSONObject from, JSONObject to) {
        double north = (to.optDouble("latitude") - from.optDouble("latitude")) * 111195;
        double east = (to.optDouble("longitude") - from.optDouble("longitude")) * 111195
                * Math.cos(Math.toRadians(from.optDouble("latitude")));
        return new double[]{east, north};
    }
}
