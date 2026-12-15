package org.chargajoe.chajajwo;

import java.util.Collections;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class CityBusMotionTest {
    private final CityBusFeed.Route route=CityBusFeed.ROUTES.get(0);

    @Test public void newObservationStartsFromTheCurrentlyDisplayedPosition() {
        CityBusMotion motion=new CityBusMotion(new JSONObject());
        motion.position(bus(37.460,126.950,10),10);
        CityBusFeed.Vehicle second=bus(37.460,126.952,20);
        assertEquals(126.950,motion.position(second,20).lng,1e-8);
        assertEquals(126.951,motion.position(second,25).lng,1e-8);
        CityBusFeed.Vehicle third=bus(37.460,126.953,25);
        assertEquals(126.951,motion.position(third,25).lng,1e-8);
        assertEquals(126.953,motion.position(third,35).lng,1e-8);
    }

    @Test public void repeatedCoordinatesDoNotRestartTheGlideAndExpiryDiscardsIt() {
        CityBusMotion motion=new CityBusMotion(new JSONObject());
        motion.position(bus(37.460,126.950,10),10);
        CityBusFeed.Vehicle second=bus(37.460,126.951,20);
        motion.position(second,20);
        motion.position(bus(37.460,126.951,25),25);
        assertEquals(126.951,motion.position(second,30).lng,1e-8);
        motion.retain(Collections.emptySet());
        assertEquals(126.950,motion.position(bus(37.460,126.950,110),110).lng,1e-8);
    }

    @Test public void onRoadGlideFollowsTheTurnAndSnapsOnlyTheDrawnLocation() throws Exception {
        JSONObject config=new JSONObject("{\"routes\":{\"5511\":[[37.46,126.95],[37.46,126.951],[37.461,126.951],[37.461,126.95]]}}");
        CityBusMotion motion=new CityBusMotion(config);
        motion.position(bus(37.45994,126.9501,10),10);
        CityBusFeed.Vehicle second=bus(37.46092,126.95104,20);
        motion.position(second,20);
        CircularTracker.Point middle=motion.position(second,25);
        assertTrue(middle.lat==37.46||middle.lng==126.951);
        CircularTracker.Point end=motion.position(second,30);
        assertEquals(126.951,end.lng,1e-7);
        assertEquals(126.95104,second.lng,1e-8);
    }

    @Test public void distantJumpDoesNotSweepAcrossTheMap() {
        CityBusMotion motion=new CityBusMotion(new JSONObject());
        motion.position(bus(37.460,126.950,10),10);
        assertEquals(126.96,motion.position(bus(37.460,126.96,20),20).lng,1e-8);
    }

    private CityBusFeed.Vehicle bus(double lat,double lng,long seconds){
        return new CityBusFeed.Vehicle(route,"123","", "",lat,lng,seconds*1000,seconds);
    }
}
