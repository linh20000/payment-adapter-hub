package com.payment.service;

import com.payment.dto.provider.ProviderDTO;
import com.payment.entity.Provider;
import com.payment.repository.ProviderRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProviderService {

    private final ProviderRepository providerRepository;

    public ProviderDTO register(ProviderDTO request) {
        log.info("[Provider][Register] Request received: provider={}, merchant={}",
                request.getProvider(), request.getMerchantId());

        Provider provider = providerRepository
                .findByMerchantIdAndProvider(request.getMerchantId(), request.getProvider())
                .orElseGet(() -> {
                    log.info("[Provider][Register] Provider not found → creating new");
                    return new Provider();
                });

        provider.setMerchantId(request.getMerchantId());
        provider.setProvider(request.getProvider());
        provider.setProviderExtra(request.getProviderExtra());
        provider.setActive(Objects.requireNonNullElse(request.getStatus(), true));
        providerRepository.save(provider);

        log.info("[Provider][Register] Provider saved successfully: id={}, provider:{}, merchant:{}", provider.getId(), provider.getProvider(), provider.getMerchantId());
        return request;
    }

    public void unregister(String merchantId, String provider) {
        log.warn("[Provider][Unregister] Request to delete provider: merchant={}, provider={}",
                merchantId, provider);

        Provider providerEntity = providerRepository
                .findByMerchantIdAndProvider(merchantId, provider)
                .orElseThrow(() -> {
                    log.error("[Provider][Unregister] Provider not found: merchant={}, provider={}",
                            merchantId, provider);
                    return new EntityNotFoundException("Provider not found");
                });

        providerRepository.delete(providerEntity);

        log.info("[Provider][Unregister] Provider deleted: id={}", providerEntity.getId());
    }

    public void enable(String merchantId, String providerName) {
        log.info("[Provider][Enable] Enable provider: merchant={}, provider={}",
                merchantId, providerName);

        Provider provider = providerRepository
                .findByMerchantIdAndProvider(merchantId, providerName)
                .orElseThrow(() -> {
                    log.error("[Provider][Unregister] Provider not found: merchant={}, provider={}",
                            merchantId, providerName);
                    return new EntityNotFoundException("Provider not found");
                });

        provider.setActive(true);
        providerRepository.save(provider);

        log.info("[Provider][Enable] Provider enabled: id={}", provider.getId());
    }

    public void disable(String merchantId, String providerName) {
        log.info("[Provider][Disable] Disable provider: merchant={}, provider={}",
                merchantId, providerName);

        Provider provider = providerRepository
                .findByMerchantIdAndProvider(merchantId, providerName)
                .orElseThrow(() -> {
                    log.error("[Provider][Unregister] Provider not found: merchant={}, provider={}",
                            merchantId, providerName);
                    return new EntityNotFoundException("Provider not found");
                });
        provider.setActive(false);
        providerRepository.save(provider);

        log.info("[Provider][Disable] Provider disabled: id={}", provider.getId());
    }
}
