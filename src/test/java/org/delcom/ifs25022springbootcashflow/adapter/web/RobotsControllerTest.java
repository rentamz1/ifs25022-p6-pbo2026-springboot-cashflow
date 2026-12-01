package org.delcom.ifs25022springbootcashflow.adapter.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RobotsControllerTest {
    @Test
    void servesValidRobotsDirectives() {
        assertEquals("User-agent: *\nAllow: /\n", new RobotsController().robots());
    }
}
