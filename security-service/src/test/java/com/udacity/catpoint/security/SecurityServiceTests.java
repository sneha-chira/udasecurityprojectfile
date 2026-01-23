package com.udacity.catpoint.security;

import com.udacity.catpoint.image.ImageService;
import com.udacity.catpoint.security.data.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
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
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        Sensor sensor = new Sensor("Front Door", SensorType.DOOR);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository, atLeastOnce()).setAlarmStatus(AlarmStatus.ALARM);
    }
    @Test
    void alarmStatus_catDetectedWhileArmed_systemChangesToAlarm() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        
        securityService.processImage(mock(BufferedImage.class));
        verify(securityRepository, atLeastOnce()).setAlarmStatus(AlarmStatus.ALARM);
    }
    @Test
    void alarmStatus_systemDisarmed_alarmResetsToNoAlarm() {
        securityService.setArmingStatus(ArmingStatus.DISARMED);
        verify(securityRepository, times(1)).setAlarmStatus(AlarmStatus.NO_ALARM);
    }
    @Test
    void sensorDeactivated_whileAlarmPending_resetsToNoAlarm() {
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        Sensor sensor = new Sensor("Back Window", SensorType.WINDOW);
        sensor.setActive(true);
        
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    @Test
    void sensorDeactivated_whileAlarmActive_staysInAlarm() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.ALARM);
        Sensor sensor = new Sensor("Side Door", SensorType.DOOR);
        sensor.setActive(true);
        
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.PENDING_ALARM);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
    }
    @Test
    void processImage_noCatDetectedWhileArmedHomeAndNotInAlarm_resetsAlarm() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(false);
        
        securityService.processImage(mock(BufferedImage.class));
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }
    
    @Test
    void processImage_noCatDetectedWhileInAlarm_staysInAlarm() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.ALARM);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(false);
        
        securityService.processImage(mock(BufferedImage.class));
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
    }
    @Test
    void statusListeners_areNotifiedOnAlarmChange() {
        com.udacity.catpoint.security.application.StatusListener mockListener = mock(com.udacity.catpoint.security.application.StatusListener.class);
        securityService.addStatusListener(mockListener);
        
        securityService.setAlarmStatus(AlarmStatus.ALARM);
        verify(mockListener).notify(AlarmStatus.ALARM);
        
        securityService.removeStatusListener(mockListener);
    }

    @Test
    void manageSensors_callsRepositoryMethods() {
        Sensor sensor = new Sensor("Garden", SensorType.MOTION);
        
        securityService.addSensor(sensor);
        verify(securityRepository).addSensor(sensor);
        
        securityService.removeSensor(sensor);
        verify(securityRepository).removeSensor(sensor);
    }
    
    @ParameterizedTest
    @MethodSource("provideSensorTypes")
    void sensorActivated_whileArmed_systemChangesToAlarm(SensorType sensorType) {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        Sensor sensor = new Sensor("Test Sensor", sensorType);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository, atLeastOnce()).setAlarmStatus(AlarmStatus.ALARM);
    }
    
    static Stream<Arguments> provideSensorTypes() {
        return Stream.of(
            Arguments.of(SensorType.DOOR),
            Arguments.of(SensorType.WINDOW),
            Arguments.of(SensorType.MOTION)
        );
    }
    
    @ParameterizedTest
    @MethodSource("provideArmingStatuses")
    void setArmingStatus_disarmed_resetsAlarmToNoAlarm(ArmingStatus armingStatus) {
        when(securityRepository.getArmingStatus()).thenReturn(armingStatus);
        securityService.setArmingStatus(ArmingStatus.DISARMED);
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
        verify(securityRepository).setArmingStatus(ArmingStatus.DISARMED);
    }
    
    static Stream<Arguments> provideArmingStatuses() {
        return Stream.of(
            Arguments.of(ArmingStatus.ARMED_HOME),
            Arguments.of(ArmingStatus.ARMED_AWAY),
            Arguments.of(ArmingStatus.DISARMED)
        );
    }
    
    @Test
    void sensorActivated_whileDisarmed_noAlarmChange() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        Sensor sensor = new Sensor("Front Door", SensorType.DOOR);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository, never()).setAlarmStatus(any(AlarmStatus.class));
    }
    
    @Test
    void sensorDeactivated_whileDisarmed_noAlarmChange() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        Sensor sensor = new Sensor("Front Door", SensorType.DOOR);
        sensor.setActive(true);
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository, never()).setAlarmStatus(any(AlarmStatus.class));
    }
    
    @Test
    void catDetected_whileArmedAway_noAlarmChange() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_AWAY);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(mock(BufferedImage.class));
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.ALARM);
    }
    
    @Test
    void catDetected_whileDisarmed_noAlarmChange() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(mock(BufferedImage.class));
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.ALARM);
    }
    
    @Test
    void statusListeners_catDetected_notified() {
        com.udacity.catpoint.security.application.StatusListener mockListener = 
            mock(com.udacity.catpoint.security.application.StatusListener.class);
        securityService.addStatusListener(mockListener);
        
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(mock(BufferedImage.class));
        
        verify(mockListener).catDetected(true);
    }
    
    @Test
    void setArmingStatus_armedHome_noAlarmReset() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        securityService.setArmingStatus(ArmingStatus.ARMED_HOME);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
        verify(securityRepository).setArmingStatus(ArmingStatus.ARMED_HOME);
    }
    
    @Test
    void setArmingStatus_armedAway_noAlarmReset() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        securityService.setArmingStatus(ArmingStatus.ARMED_AWAY);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
        verify(securityRepository).setArmingStatus(ArmingStatus.ARMED_AWAY);
    }
    
    @Test
    void getAlarmStatus_returnsRepositoryStatus() {
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        AlarmStatus status = securityService.getAlarmStatus();
        verify(securityRepository).getAlarmStatus();
        assertEquals(AlarmStatus.PENDING_ALARM, status);
    }
    
    @Test
    void getArmingStatus_returnsRepositoryStatus() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        ArmingStatus status = securityService.getArmingStatus();
        verify(securityRepository).getArmingStatus();
        assertEquals(ArmingStatus.ARMED_HOME, status);
    }
    
    @Test
    void getSensors_returnsRepositorySensors() {
        Set<Sensor> sensors = new HashSet<>();
        sensors.add(new Sensor("Test", SensorType.DOOR));
        when(securityRepository.getSensors()).thenReturn(sensors);
        Set<Sensor> result = securityService.getSensors();
        verify(securityRepository).getSensors();
        assertSame(sensors, result);
    }
}
