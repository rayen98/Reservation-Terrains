package com.complexe.reservation.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** ENF08 : horloge que les tests font avancer, pour vérifier les délais sans attendre. */
public class HorlogeReglable extends Clock {

    private Instant instant;

    public HorlogeReglable(LocalDateTime depart) {
        this.instant = depart.toInstant(ZoneOffset.UTC);
    }

    public void avancer(Duration duree) {
        instant = instant.plus(duree);
    }

    public void regler(LocalDateTime moment) {
        instant = moment.toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
