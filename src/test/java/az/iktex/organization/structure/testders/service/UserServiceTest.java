package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.UserRepository;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PassportMapper passportMapper;

    @InjectMocks
    private UserService userService;

    private User user;
    private UserRequest userRequest;
    private UserResponse userResponse;
    private Passport passport;
    private PassportRequest passportRequest;
    private PassportResponse passportResponse;

    @BeforeEach
    void setUp() {
        user = new User();
        userRequest = mock(UserRequest.class);
        userResponse = mock(UserResponse.class);
        passport = new Passport();
        passportRequest = mock(PassportRequest.class);
        passportResponse = mock(PassportResponse.class);
    }

    @Test
    void createUser_shouldCreateUserSuccessfully() {
        when(userRequest.email()).thenReturn("test@example.com");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userMapper.toEntity(userRequest)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.createUser(userRequest);

        assertSame(userResponse, result);
        verify(userRepository).existsByEmail("test@example.com");
        verify(userMapper).toEntity(userRequest);
        verify(userRepository).save(user);
        verify(userMapper).toResponse(user);
    }

    @Test
    void createUser_shouldThrowWhenEmailAlreadyExists() {
        when(userRequest.email()).thenReturn("test@example.com");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> userService.createUser(userRequest));

        verify(userMapper, never()).toEntity(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_shouldHandleUserWithPassport() {
        when(userRequest.email()).thenReturn("test@example.com");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userMapper.toEntity(userRequest)).thenReturn(user);
        user.setPassport(passport);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.createUser(userRequest);

        assertSame(userResponse, result);
        assertSame(passport, user.getPassport());
        verify(userRepository).save(user);
    }

    @Test
    void getUserById_shouldReturnUser() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.getUserById(1L);

        assertSame(userResponse, result);
        verify(userRepository).findByIdWithPassport(1L);
    }

    @Test
    void getUserById_shouldThrowWhenNotFound() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.getUserById(1L));

        verify(userMapper, never()).toResponse(any());
    }

    @Test
    void getUserByEmail_shouldReturnUser() {
        when(userRepository.findUserByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.getUserByEmail("test@example.com");

        assertSame(userResponse, result);
        verify(userRepository).findUserByEmail("test@example.com");
    }

    @Test
    void getUserByEmail_shouldThrowWhenNotFound() {
        when(userRepository.findUserByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.getUserByEmail("missing@example.com"));

        verify(userMapper, never()).toResponse(any());
    }

    @Test
    void getAllUsers_shouldReturnFilteredUsers() {
        List<User> users = List.of(user);
        List<UserResponse> responses = List.of(userResponse);

        when(userRepository.findAllByGender(Gender.MALE)).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> result = userService.getAllUsers(Gender.MALE);

        assertEquals(responses, result);
        verify(userRepository).findAllByGender(Gender.MALE);
        verify(userRepository, never()).findAll();
    }

    @Test
    void getAllUsers_shouldReturnAllUsersWhenGenderIsNull() {
        List<User> users = List.of(user);
        List<UserResponse> responses = List.of(userResponse);

        when(userRepository.findAll()).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> result = userService.getAllUsers(null);

        assertEquals(responses, result);
        verify(userRepository).findAll();
        verify(userRepository, never()).findAllByGender(any());
    }

    @Test
    void getAllUsersWithoutPassport_shouldReturnUsers() {
        List<User> users = List.of(user);
        List<UserResponse> responses = List.of(userResponse);

        when(userRepository.findAllByPassportIsNull()).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> result = userService.getAllUsersWithoutPassport();

        assertEquals(responses, result);
        verify(userRepository).findAllByPassportIsNull();
    }

    @Test
    void updateUser_shouldUpdateSuccessfully() {
        when(userRequest.email()).thenReturn("updated@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("updated@example.com", 1L))
                .thenReturn(false);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.updateUser(1L, userRequest);

        assertSame(userResponse, result);
        verify(userMapper).updateEntity(userRequest, user);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_shouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.updateUser(1L, userRequest));

        verify(userRepository, never()).existsByEmailAndIdNot(any(), any());
        verify(userMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateUser_shouldThrowWhenEmailBelongsToAnotherUser() {
        when(userRequest.email()).thenReturn("taken@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("taken@example.com", 1L))
                .thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> userService.updateUser(1L, userRequest));

        verify(userMapper, never()).updateEntity(any(), any());
    }

    @Test
    void deleteUser_shouldDeleteSuccessfully() {
        when(userRepository.existsById(1L)).thenReturn(true);

        assertDoesNotThrow(() -> userService.deleteUser(1L));

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteUser_shouldThrowWhenUserNotFound() {
        when(userRepository.existsById(1L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> userService.deleteUser(1L));

        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void addPassportToUser_shouldAddPassportSuccessfully() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(passportMapper.toEntity(passportRequest)).thenReturn(passport);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        UserResponse result = userService.addPassportToUser(1L, passportRequest);

        assertSame(userResponse, result);
        assertSame(passport, user.getPassport());
        verify(passportMapper).toEntity(passportRequest);
    }

    @Test
    void addPassportToUser_shouldThrowWhenUserNotFound() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.addPassportToUser(1L, passportRequest));

        verify(passportMapper, never()).toEntity(any());
    }

    @Test
    void addPassportToUser_shouldThrowWhenPassportAlreadyExists() {
        user.setPassport(passport);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        assertThrows(IllegalStateException.class,
                () -> userService.addPassportToUser(1L, passportRequest));

        verify(passportMapper, never()).toEntity(any());
    }

    @Test
    void getUserPassport_shouldReturnPassport() {
        user.setPassport(passport);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(passportMapper.toResponse(passport)).thenReturn(passportResponse);

        PassportResponse result = userService.getUserPassport(1L);

        assertSame(passportResponse, result);
        verify(passportMapper).toResponse(passport);
    }

    @Test
    void getUserPassport_shouldThrowWhenUserNotFound() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.getUserPassport(1L));

        verify(passportMapper, never()).toResponse(any());
    }

    @Test
    void getUserPassport_shouldThrowWhenPassportDoesNotExist() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        assertThrows(EntityNotFoundException.class,
                () -> userService.getUserPassport(1L));

        verify(passportMapper, never()).toResponse(any());
    }

    @Test
    void deleteUserPassport_shouldDeletePassportSuccessfully() {
        user.setPassport(passport);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.deleteUserPassport(1L));

        assertNull(user.getPassport());
    }

    @Test
    void deleteUserPassport_shouldThrowWhenUserNotFound() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.deleteUserPassport(1L));
    }

    @Test
    void deleteUserPassport_shouldThrowWhenPassportDoesNotExist() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        assertThrows(EntityNotFoundException.class,
                () -> userService.deleteUserPassport(1L));

        assertNull(user.getPassport());
    }
}