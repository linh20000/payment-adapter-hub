package com.payment.controller;

import com.payment.dto.provider.ProviderDTO;
import com.payment.service.ProviderService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/${spring.version}/provider")
@AllArgsConstructor
public class ProviderController {
    @Autowired
    private ProviderService providerService;

    @PostMapping("/register")
    public ResponseEntity<ProviderDTO> registerProvider(@Validated @RequestBody ProviderDTO request) {
        ProviderDTO res = providerService.register(request);
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/unregister")
    public ResponseEntity<String> unregister(
            @RequestParam String merchantId,
            @RequestParam String provider
    ) {
        providerService.unregister(merchantId, provider);
        return ResponseEntity.ok("Provider deleted");
    }

    @PatchMapping("/enable")
    public ResponseEntity<String> enable(
            @RequestParam String merchantId,
            @RequestParam String provider
    ) {
        providerService.enable(merchantId, provider);
        return ResponseEntity.ok("Provider enabled");
    }

    @PatchMapping("/disable")
    public ResponseEntity<String> disable(
            @RequestParam String merchantId,
            @RequestParam String provider
    ) {
        providerService.disable(merchantId, provider);
        return ResponseEntity.ok("Provider disabled");
    }

}
