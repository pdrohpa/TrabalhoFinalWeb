package com.ifsp.users.services;

import com.ifsp.users.dtos.*;
import com.ifsp.users.entities.Role;
import com.ifsp.users.entities.User;
import com.ifsp.users.enums.RoleName;
import com.ifsp.users.producers.UserProducer;
import com.ifsp.users.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.ifsp.users.repositories.RoleRepository;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;

@Service
public class UserService {

    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CodigoCacheService codigoCacheService;

    @Autowired
    private UserProducer userProducer;

    public RecoveryJwtTokenDto authenticateUser(LoginUserDto loginDto) {
        var credenciais = new UsernamePasswordAuthenticationToken(loginDto.email(), loginDto.password());
        var autenticacao = authenticationManager.authenticate(credenciais);

        UserDetailsImpl userDetails = (UserDetailsImpl) autenticacao.getPrincipal();
        String jwtToken = jwtTokenService.generateToken(userDetails);

        return new RecoveryJwtTokenDto(jwtToken);
    }

    public void createUser(CreateUserDto createDto) {
        var role = Role.builder().name(createDto.role()).build();

        User novoUsuario = User.builder()
                .email(createDto.email())
                .password(passwordEncoder.encode(createDto.password()))
                .roles(List.of(role))
                .build();

        userRepository.save(novoUsuario);
    }

    public UserProfileDto getUserInformation(Authentication authentication) {
        String email = authentication.getName();

        var usuario = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        var roleNames = usuario.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        return new UserProfileDto(usuario.getId(), usuario.getEmail(), usuario.getName(), roleNames);
    }
    public User updateProfile(String email, UpdateProfileDto dto) {
        User usuario = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
        usuario.setName(dto.name());
        Role role = roleRepository.findByName(dto.role())
                .orElseGet(() -> {
                    Role nova = new Role();
                    nova.setName(dto.role());
                    return roleRepository.save(nova);
                });
        usuario.setRoles(new ArrayList<>(List.of(role)));
        userRepository.save(usuario);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
    }
    public RecoveryJwtTokenDto generateTokenForEmail(String email) {
        User usuario = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
        UserDetailsImpl userDetails = new UserDetailsImpl(usuario);
        String jwtToken = jwtTokenService.generateToken(userDetails);
        return new RecoveryJwtTokenDto(jwtToken);
    }
    public void requestCode(String email) {
        userRepository.findByEmail(email).orElseGet(() -> {
            Role role = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                    .orElseGet(() -> {
                        Role nova = new Role();
                        nova.setName(RoleName.ROLE_CUSTOMER);
                        return roleRepository.save(nova);
                    });

            User temp = User.builder()
                    .email(email)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .roles(new ArrayList<>(List.of(role)))
                    .build();
            return userRepository.save(temp);
        });

        String codigo = String.format("%06d", new SecureRandom().nextInt(1_000_000));
        codigoCacheService.armazenar(email, codigo);

        EmailDto emailDto = new EmailDto(
                UUID.randomUUID(),
                email,
                "Seu código de acesso",
                "Seu código de verificação é: " + codigo + "\nEle só pode ser utilizado uma vez!."
        );

        userProducer.publishMensagemEmail(emailDto);
    }

    public boolean verifyCode(String email, String codigo) {
        String codigoArmazenado = codigoCacheService.obter(email);
        if (codigoArmazenado != null && codigoArmazenado.equals(codigo)) {
            codigoCacheService.remover(email);
            return true;
        }
        return false;
    }
}
