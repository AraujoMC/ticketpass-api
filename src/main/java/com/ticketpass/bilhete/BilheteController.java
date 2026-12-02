package com.ticketpass.bilhete;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints REST para emissão, consulta, cancelamento e QR Code de bilhetes.
 */
@RestController
@RequestMapping("/api/bilhetes")
@Tag(name = "Bilhetes", description = "Emissão, consulta, cancelamento e QR Code de bilhetes")
public class BilheteController {

    private final BilheteService bilheteService;

    public BilheteController(BilheteService bilheteService) {
        this.bilheteService = bilheteService;
    }

    @PostMapping
    @Operation(summary = "Emitir um novo bilhete")
    public ResponseEntity<BilheteResponse> emitir(@Valid @RequestBody EmitirBilheteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bilheteService.emitir(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar bilhete por id")
    public ResponseEntity<BilheteResponse> obterPorId(@PathVariable Long id) {
        return ResponseEntity.ok(bilheteService.obterPorId(id));
    }

    @GetMapping("/{id}/completo")
    @Operation(summary = "Consultar bilhete completo com QR Code em Base64")
    public ResponseEntity<BilheteCompletoResponse> obterCompleto(@PathVariable Long id) {
        return ResponseEntity.ok(bilheteService.obterCompleto(id));
    }

    @GetMapping(value = "/{id}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Gerar imagem PNG do QR Code do bilhete")
    public ResponseEntity<byte[]> obterQrCode(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(bilheteService.gerarQrCode(id));
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar um bilhete emitido")
    public ResponseEntity<BilheteResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(bilheteService.cancelar(id));
    }
}
