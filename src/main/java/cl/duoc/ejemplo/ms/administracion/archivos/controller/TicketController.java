
package cl.duoc.ejemplo.ms.administracion.archivos.controller;

import cl.duoc.ejemplo.ms.administracion.archivos.service.TicketPdfService;
import cl.duoc.ejemplo.ms.administracion.archivos.service.AwsS3Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketPdfService ticketPdfService;
    private final AwsS3Service awsS3Service;

    @Value("${app.s3.bucket}")
    private String bucket;

    public TicketController(
            TicketPdfService ticketPdfService,
            AwsS3Service awsS3Service) {
        this.ticketPdfService = ticketPdfService;
        this.awsS3Service = awsS3Service;
    }

    @PostMapping("/generar")
    public ResponseEntity<?> generarTicket(
            @RequestBody Map<String, String> datos) {

        try {
            String nombre = datos.get("nombre");
            String eventoId = datos.get("eventoId");
            String usuarioId = datos.get("usuarioId");
            String ticketId = datos.get("ticketId");

            if (nombre == null || eventoId == null
                    || usuarioId == null || ticketId == null
                    || nombre.isBlank() || eventoId.isBlank()
                    || usuarioId.isBlank() || ticketId.isBlank()) {
                return ResponseEntity.badRequest()
                        .body("Debe ingresar nombre, eventoId, usuarioId y ticketId");
            }

            Path archivo = ticketPdfService.generarTicket(
                    nombre, eventoId, usuarioId, ticketId);

            String key = eventoId + "/" + usuarioId + "/" + ticketId + ".pdf";

            awsS3Service.upload(bucket, key, archivo);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Ticket generado y subido correctamente",
                    "archivo", archivo.toString(),
                    "bucket", bucket,
                    "s3Key", key
            ));

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al generar el ticket: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al almacenar el ticket: " + e.getMessage());
        }
    }

    @PutMapping("/actualizar")
    public ResponseEntity<?> actualizarTicket(
            @RequestBody Map<String, String> datos) {

        try {
            String nombre = datos.get("nombre");
            String eventoId = datos.get("eventoId");
            String usuarioId = datos.get("usuarioId");
            String ticketId = datos.get("ticketId");

            if (nombre == null || eventoId == null
                    || usuarioId == null || ticketId == null
                    || nombre.isBlank() || eventoId.isBlank()
                    || usuarioId.isBlank() || ticketId.isBlank()) {
                return ResponseEntity.badRequest()
                        .body("Debe ingresar nombre, eventoId, usuarioId y ticketId");
            }

            String key = eventoId + "/" + usuarioId + "/" + ticketId + ".pdf";

            if (!awsS3Service.exists(bucket, key)) {
                return ResponseEntity.notFound().build();
            }

            Path archivo = ticketPdfService.generarTicket(
                    nombre, eventoId, usuarioId, ticketId);

            awsS3Service.upload(bucket, key, archivo);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Ticket actualizado correctamente",
                    "nombreActualizado", nombre,
                    "bucket", bucket,
                    "s3Key", key
            ));

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al actualizar el ticket: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al almacenar el ticket: " + e.getMessage());
        }
    }
}

