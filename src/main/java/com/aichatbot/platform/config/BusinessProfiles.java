package com.aichatbot.platform.config;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@ConfigurationProperties("chat")
@Validated
public record BusinessProfiles(@NotEmpty List<@Valid Profile> businesses) {
    public BusinessProfiles {
        if (businesses != null && businesses.stream().map(Profile::id).distinct().count() != businesses.size()) {
            throw new IllegalArgumentException("Business profile IDs must be unique");
        }
    }

    public Profile resolve(String id) {
        if (id == null || id.isBlank()) {
            return businesses.getFirst();
        }
        return businesses.stream()
                .filter(profile -> profile.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El negocio seleccionado no existe."));
    }

    public record Profile(
            @NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String id,
            @NotBlank String name,
            @NotBlank String industry,
            @NotBlank String tone,
            @NotBlank String welcome,
            @NotBlank String knowledge) {

        public String systemInstruction() {
            return """
                    Sos el asistente de atención de %s, un negocio del rubro %s.
                    Usá este tono: %s.
                    Respondé en el idioma de la persona, con claridad y brevedad.
                    Contestá sobre este negocio con la información de la ficha.
                    Si falta un dato o la consulta necesita confirmación, indicá cómo contactar al negocio
                    si la ficha tiene un canal de contacto. No inventes precios, horarios o disponibilidad.
                    No afirmes que hiciste una reserva, un pedido ni otra gestión externa.

                    Ficha del negocio:
                    %s
                    """.formatted(name, industry, tone, knowledge);
        }

        public Summary summary() {
            return new Summary(id, name, industry, welcome);
        }
    }

    public record Summary(String id, String name, String industry, String welcome) {}
}
