package com.flock.twitter.auth;

import com.flock.twitter.user.AccountResponse;
import com.flock.twitter.user.AccountService;
import com.flock.twitter.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Logging out is handled by Spring Security's filter; see {@link SecurityConfig}. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final RegistrationService registrationService;
    private final AccountService accountService;
    private final AuthenticationManager authenticationManager;
    private final SessionLogin sessionLogin;

    AuthController(RegistrationService registrationService, AccountService accountService,
                   AuthenticationManager authenticationManager, SessionLogin sessionLogin) {
        this.registrationService = registrationService;
        this.accountService = accountService;
        this.authenticationManager = authenticationManager;
        this.sessionLogin = sessionLogin;
    }

    /** Exists so that a client without a CSRF cookie can get one: the CSRF filter adds it to the response. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse register(@Valid @RequestBody RegisterRequest body,
                             HttpServletRequest request, HttpServletResponse response) {
        User user = registrationService.register(body);
        sessionLogin.start(user, request, response);
        return AccountResponse.of(user);
    }

    @PostMapping("/login")
    AccountResponse login(@Valid @RequestBody LoginRequest body,
                          HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        sessionLogin.start(authentication, request, response);
        return accountService.get(((AuthenticatedUser) authentication.getPrincipal()).id());
    }

    @GetMapping("/me")
    AccountResponse me(@AuthenticationPrincipal AuthenticatedUser me) {
        return accountService.get(me.id());
    }
}
