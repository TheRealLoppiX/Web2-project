package br.edu.ifsertaope.assistencia.config;

import java.io.Serial;
import java.io.Serializable;
import java.time.Clock;
import java.time.ZoneId;

public final class RelogioAssistencia implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Recife");

    private final transient Clock clock;

    private RelogioAssistencia() {
        if (Instancia.UNICA != null) {
            throw new IllegalStateException(
                    "RelogioAssistencia é um Singleton: use RelogioAssistencia.getInstancia().");
        }
        this.clock = Clock.tickSeconds(FUSO_HORARIO);
    }

    public static RelogioAssistencia getInstancia() {
        return Instancia.UNICA;
    }

    public Clock clock() {
        return clock;
    }

    public ZoneId fusoHorario() {
        return clock.getZone();
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        throw new CloneNotSupportedException("RelogioAssistencia é um Singleton e não pode ser clonado.");
    }

    @Serial
    private Object readResolve() {
        return getInstancia();
    }

    private static final class Instancia {
        private static final RelogioAssistencia UNICA = new RelogioAssistencia();
    }
}
