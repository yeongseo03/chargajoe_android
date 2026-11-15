package org.chargajoe.chajajwo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntToDoubleFunction;

/** Counts overlapping icons without moving a vehicle away from its observed coordinate. */
final class ShuttleMarkerLayout {
    static final class Marker {
        final String id;
        final double x, y;
        final boolean inViewport;

        Marker(String id, double x, double y) {
            this(id, x, y, true);
        }

        Marker(String id, double x, double y, boolean inViewport) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.inViewport = inViewport;
        }
    }

    private static final class Group {
        final Marker leader;
        final List<Marker> members = new ArrayList<>();

        Group(Marker leader) {
            this.leader = leader;
            members.add(leader);
        }
    }

    /** A positive count belongs to the visible representative; zero denotes its members. */
    static Map<String, Integer> counts(List<Marker> markers, double height,
            IntToDoubleFunction width, double gap) {
        List<Marker> sorted = new ArrayList<>(markers);
        // A vehicle outside the usable map must never conceal a vehicle inside it.
        sorted.sort(Comparator.comparing((Marker marker) -> !marker.inViewport)
                .thenComparing(marker -> marker.id));
        List<Group> groups = new ArrayList<>();
        for (Marker marker : sorted) groups.add(new Group(marker));
        boolean merged;
        do {
            merged = false;
            outer: for (int i = 0; i < groups.size(); i++) {
                Group a = groups.get(i);
                for (int j = i + 1; j < groups.size(); j++) {
                    Group b = groups.get(j);
                    double horizontal = (width.applyAsDouble(a.members.size())
                            + width.applyAsDouble(b.members.size())) / 2 + gap;
                    if (Math.abs(a.leader.x - b.leader.x) < horizontal
                            && Math.abs(a.leader.y - b.leader.y) < height + gap) {
                        a.members.addAll(b.members);
                        groups.remove(j);
                        merged = true;
                        break outer;
                    }
                }
            }
            // A count pill is wider than a single icon; recheck its final bounds.
        } while (merged);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Group group : groups) {
            for (Marker member : group.members) counts.put(member.id, 0);
            counts.put(group.leader.id, group.members.size());
        }
        return counts;
    }
}
