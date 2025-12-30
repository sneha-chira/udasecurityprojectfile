package com.udacity.catpoint.security;

import com.udacity.catpoint.image.ImageService;
import com.udacity.catpoint.security.data.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.awt.image.BufferedImage;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SecurityServiceTests{

    private SecurityService securityService;

    @Mock
    private SecurityRepository securityRepository;

    @Mock
    private ImageService imageService;

    @BeforeEach
    void init() {
        securityService = new SecurityService(securityRepository, imageService);
    }
    @Test
    void alarmStatus_sensorActivatedWhileArmed_systemChangesToAlarm() {
        // 1. Arrange: Set system to Armed and create a sensor
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);
        Sensor sensor = new Sensor("Front Door", SensorType.DOOR);

        // 2. Act: Activate the sensor
        securityService.changeSensorActivationStatus(sensor, true);

        // 3. Assert: Verify the repository was told to set status to ALARM
        verify(securityRepository, atLeastOnce()).setAlarmStatus(AlarmStatus.ALARM);
    }
    @Test
    void alarmStatus_catDetectedWhileArmed_systemChangesToAlarm() {
        // 1. Arrange: System is Armed Home and No Alarm
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);
        
        // 2. Act: Image service finds a cat (cat score > 0.5)
        securityService.processImage(mock(BufferedImage.class));

        // 3. Assert: Verify status becomes ALARM
        verify(securityRepository, atLeastOnce()).setAlarmStatus(AlarmStatus.ALARM);
    }
}
