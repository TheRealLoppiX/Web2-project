package br.edu.ifsertaope.assistencia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class RelogioAssistenciaTest {

    @Test
    void sempreRetornaAMesmaInstancia() {
        assertThat(RelogioAssistencia.getInstancia()).isSameAs(RelogioAssistencia.getInstancia());
    }

    @Test
    void mesmaInstanciaEntreThreadsConcorrentes() throws InterruptedException {
        Set<RelogioAssistencia> instancias = ConcurrentHashMap.newKeySet();
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 100; i++) {
            executor.submit(() -> {
                largada.await();
                return instancias.add(RelogioAssistencia.getInstancia());
            });
        }
        largada.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

        assertThat(instancias).hasSize(1);
    }

    @Test
    void classeFinalComConstrutorPrivado() {
        assertThat(Modifier.isFinal(RelogioAssistencia.class.getModifiers())).isTrue();
        assertThat(RelogioAssistencia.class.getDeclaredConstructors())
                .allMatch(construtor -> Modifier.isPrivate(construtor.getModifiers()));
    }

    @Test
    void reflexaoNaoCriaSegundaInstancia() throws Exception {
        RelogioAssistencia.getInstancia();
        Constructor<RelogioAssistencia> construtor = RelogioAssistencia.class.getDeclaredConstructor();
        construtor.setAccessible(true);

        assertThatThrownBy(construtor::newInstance)
                .isInstanceOf(InvocationTargetException.class)
                .cause()
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Singleton");
    }

    @Test
    void serializacaoPreservaAInstanciaUnica() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream saida = new ObjectOutputStream(bytes)) {
            saida.writeObject(RelogioAssistencia.getInstancia());
        }

        Object copia;
        try (ObjectInputStream entrada = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copia = entrada.readObject();
        }

        assertThat(copia).isSameAs(RelogioAssistencia.getInstancia());
    }

    @Test
    void clonagemNaoEhPermitida() throws Exception {
        Method clone = RelogioAssistencia.class.getDeclaredMethod("clone");
        clone.setAccessible(true);

        assertThatThrownBy(() -> clone.invoke(RelogioAssistencia.getInstancia()))
                .isInstanceOf(InvocationTargetException.class)
                .cause()
                .isInstanceOf(CloneNotSupportedException.class);
    }

    @Test
    void usaFusoDeRecifeEmSegundosInteiros() {
        RelogioAssistencia relogio = RelogioAssistencia.getInstancia();

        assertThat(relogio.fusoHorario()).isEqualTo(ZoneId.of("America/Recife"));
        assertThat(LocalDateTime.now(relogio.clock()).getNano()).isZero();
    }

    @Test
    void beanDoSpringReutilizaOSingleton() {
        assertThat(new ClockConfig().clock()).isSameAs(RelogioAssistencia.getInstancia().clock());
    }
}
