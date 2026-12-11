package com.studytracker.push;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.entity.PushKeys;
import com.studytracker.repository.PushKeysRepository;

/**
 * Chaves VAPID: as das variaveis VAPID_PUBLIC_KEY / VAPID_PRIVATE_KEY, se definidas; senao um par gerado
 * no primeiro uso e guardado no banco (assim o push funciona sem configurar nada).
 */
@Component
public class PushKeyProvider {

    private final PushKeysRepository repository;
    private final String configuredPublic;
    private final String configuredPrivate;
    private volatile WebPushCrypto.KeyPairB64 cached;

    public PushKeyProvider(PushKeysRepository repository,
                           @Value("${app.push.vapid-public-key:}") String configuredPublic,
                           @Value("${app.push.vapid-private-key:}") String configuredPrivate) {
        this.repository = repository;
        this.configuredPublic = configuredPublic;
        this.configuredPrivate = configuredPrivate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public WebPushCrypto.KeyPairB64 keys() {
        if (cached != null) return cached;
        if (!configuredPublic.isBlank() && !configuredPrivate.isBlank()) {
            cached = new WebPushCrypto.KeyPairB64(configuredPublic.trim(), configuredPrivate.trim());
            return cached;
        }
        PushKeys stored = repository.findById(PushKeys.SINGLETON_ID).orElse(null);
        if (stored == null) {
            WebPushCrypto.KeyPairB64 generated = WebPushCrypto.generateVapidKeys();
            stored = new PushKeys();
            stored.setId(PushKeys.SINGLETON_ID);
            stored.setPublicKey(generated.publicKey());
            stored.setPrivateKey(generated.privateKey());
            // Duas requisicoes gerando ao mesmo tempo: a segunda falha na chave primaria e a proxima le a primeira
            repository.saveAndFlush(stored);
        }
        cached = new WebPushCrypto.KeyPairB64(stored.getPublicKey(), stored.getPrivateKey());
        return cached;
    }
}
