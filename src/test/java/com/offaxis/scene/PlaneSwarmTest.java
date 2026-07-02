package com.offaxis.scene;

import com.offaxis.Params;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class PlaneSwarmTest {
    @Test
    void advanceMovesTowardViewer() {
        Params p = new Params();
        PlaneInstance pi = new PlaneInstance();
        pi.z = -50f; pi.speed = 10f;
        PlaneSwarm.advance(pi, 1.0f, p, new Random(1));
        assertEquals(-40f, pi.z, 1e-4);
    }

    @Test
    void advanceRespawnsPastDespawn() {
        Params p = new Params();
        PlaneInstance pi = new PlaneInstance();
        pi.z = 25f; pi.speed = 20f; // 25 + 20*1 = 45 > DESPAWN_Z(30) -> respawn
        PlaneSwarm.advance(pi, 1.0f, p, new Random(1));
        assertEquals(PlaneSwarm.SPAWN_Z, pi.z, 1e-4);
        assertTrue(Math.abs(pi.x) <= PlaneSwarm.X_RANGE);
        assertTrue(Math.abs(pi.y) <= PlaneSwarm.Y_RANGE);
        assertTrue(pi.speed >= p.speedMin && pi.speed <= p.speedMax);
    }

    @Test
    void respawnBoundsAndSpeedRange() {
        Params p = new Params();
        Random rng = new Random(7);
        for (int i = 0; i < 500; i++) {
            PlaneInstance pi = new PlaneInstance();
            PlaneSwarm.respawn(pi, p, rng, true);
            assertTrue(Math.abs(pi.x) <= PlaneSwarm.X_RANGE, "x in range");
            assertTrue(Math.abs(pi.y) <= PlaneSwarm.Y_RANGE, "y in range");
            assertTrue(pi.speed >= p.speedMin && pi.speed <= p.speedMax, "speed in range");
            assertTrue(pi.z >= PlaneSwarm.SPAWN_Z && pi.z <= 0f, "initial spread z in [-80,0]");
        }
    }

    @Test
    void seededRngIsDeterministic() {
        Params p = new Params();
        PlaneInstance a = new PlaneInstance(), b = new PlaneInstance();
        PlaneSwarm.respawn(a, p, new Random(42), false);
        PlaneSwarm.respawn(b, p, new Random(42), false);
        assertEquals(a.x, b.x, 1e-6);
        assertEquals(a.y, b.y, 1e-6);
        assertEquals(a.speed, b.speed, 1e-6);
        assertEquals(a.phase, b.phase, 1e-6);
    }
}
