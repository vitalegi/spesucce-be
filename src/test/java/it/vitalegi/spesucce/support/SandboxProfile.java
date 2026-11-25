package it.vitalegi.spesucce.support;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

/**
 * Profilo di test con login simulato attivo: ogni richiesta sceglie l'utente con l'header X-Sandbox-User.
 * Permette di far agire piu' utenti nello stesso test.
 */
public class SandboxProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of("spesucce.auth.sandbox.enabled", "true");
    }
}
