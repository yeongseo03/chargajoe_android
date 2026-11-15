package org.chargajoe.chajajwo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShuttleMarkerLayoutTest {
    ShuttleMarkerLayout.Marker marker(String id, double x, double y) {
        return new ShuttleMarkerLayout.Marker(id, x, y);
    }
    Map<String, Integer> counts(List<ShuttleMarkerLayout.Marker> markers) {
        return ShuttleMarkerLayout.counts(markers, 40, count -> count > 1 ? 64 : 40, 4);
    }

    @Test public void sharedCoordinateShowsAllThreeVehiclesInOneCount() {
        Map<String, Integer> counts = counts(Arrays.asList(
                marker("a", 100, 100), marker("b", 100, 100),
                marker("c", 100, 100), marker("d", 250, 250)));
        assertEquals(Integer.valueOf(3), counts.get("a"));
        assertEquals(Integer.valueOf(0), counts.get("b"));
        assertEquals(Integer.valueOf(0), counts.get("c"));
        assertEquals(Integer.valueOf(1), counts.get("d"));
        assertEquals(4, counts.values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test public void zoomingOrMovingApartRestoresIndividualMarkers() {
        List<ShuttleMarkerLayout.Marker> close = Arrays.asList(marker("a", 0, 0), marker("b", 30, 0));
        assertEquals(Integer.valueOf(2), counts(close).get("a"));
        Map<String, Integer> apart = counts(
                Arrays.asList(marker("a", 0, 0), marker("b", 90, 0)));
        assertEquals(Integer.valueOf(1), apart.get("a"));
        assertEquals(Integer.valueOf(1), apart.get("b"));
        assertEquals("Layout must not offset an observation", 30, close.get(1).x, 0);
    }

    @Test public void representativeDoesNotDependOnFeedOrHashMapOrder() {
        List<ShuttleMarkerLayout.Marker> markers = Arrays.asList(
                marker("c", 10, 10), marker("a", 10, 10), marker("b", 10, 10));
        Map<String, Integer> first = counts(markers);
        Collections.reverse(markers);
        assertEquals(first, counts(markers));
        assertEquals(Integer.valueOf(3), first.get("a"));
    }

    @Test public void emptyAndNonOverlappingMarkersNeverLoseVehicles() {
        assertTrue(counts(Collections.emptyList()).isEmpty());
        Map<String, Integer> counts = counts(
                Arrays.asList(marker("a", 0, 0), marker("b", 44, 0)));
        assertEquals(Integer.valueOf(1), counts.get("a"));
        assertEquals(Integer.valueOf(1), counts.get("b"));
    }

    @Test public void widerCountPillCannotConcealANeighboringVehicle() {
        Map<String, Integer> counts = counts(Arrays.asList(marker("a", 0, 0),
                marker("b", 0, 0), marker("c", 0, 0), marker("d", 45, 0)));
        assertEquals(Integer.valueOf(4), counts.get("a"));
        assertEquals(Integer.valueOf(0), counts.get("d"));
    }

    @Test public void offscreenVehicleCannotBecomeRepresentativeOfVisibleVehicle() {
        Map<String, Integer> counts = counts(Arrays.asList(
                new ShuttleMarkerLayout.Marker("a", -35, 100, false),
                new ShuttleMarkerLayout.Marker("b", 5, 100, true)));
        assertEquals(Integer.valueOf(0), counts.get("a"));
        assertEquals(Integer.valueOf(2), counts.get("b"));
    }
}
