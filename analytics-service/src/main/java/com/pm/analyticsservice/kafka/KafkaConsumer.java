package com.pm.analyticsservice.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import patient.events.PatientEvent;

@Service
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);

    @KafkaListener(topics = "patient-event", groupId = "analytics-service")
    public void consumeEvent(byte[] event){

        // Here you would deserialize the event and process it as needed
        // For example, you could convert the byte array back to a PatientEvent object
        // and then save it to your database or perform other analytics operations.

        // convert byte array to PatientEvent object (you would need to implement this method)
        try {
            PatientEvent patientEvent = PatientEvent.parseFrom(event);

            // perform any analytics related service here

            log.info("Received PatientEvent: [PatientId={}, PatientName={}, PatientEmail={}]",
                    patientEvent.getId(),
                    patientEvent.getName(),
                    patientEvent.getEmail());
        } catch (InvalidProtocolBufferException e) {
            log.error("Error deserializing event: {}", e.getMessage());
        }
    }
}
