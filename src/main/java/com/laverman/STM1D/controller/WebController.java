package com.laverman.STM1D.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String showSplashPage() { return "splash"; }

    @GetMapping("/login-page")
    public String showLoginPage() { return "login"; }

    @GetMapping("/register-page")
    public String showRegisterPage() { return "register"; }

    @GetMapping("/wod-timer")
    public String wodTimer() { return "wod-timer"; }

    @GetMapping("/home")
    public String showHomePage() { return "home"; }

    @GetMapping("/trainingplan")
    public String showTrainingPlanPage() { return "trainingplan"; }

    @GetMapping("/workouts")
    public String showWorkoutsPage() { return "workouts"; }

    @GetMapping("/profiel")
    public String showProfielPage() { return "profiel"; }

    @GetMapping("/leaderboard")
    public String showLeaderboardPage() { return "leaderboard"; }

    @GetMapping("/contact")
    public String showContactPage() { return "contact"; }

    @GetMapping("/personal-records")
    public String showPersonalRecordsPage() { return "personal-records"; }

    @GetMapping("/wachtwoord-vergeten")
    public String showWachtwoordVergetenPage() { return "wachtwoord-vergeten"; }

    @GetMapping("/reset-password")
    public String showResetPasswordPage() { return "reset-password"; }

    @GetMapping("/notities")
    public String showNotitiesPage() { return "notities"; }

    @GetMapping("/atleet-aanmelding")
    public String showAtleetAanmeldingPage() { return "atleet-aanmelding"; }

    @GetMapping("/admin/atleten")
    public String showAdminAtletenPage() { return "admin-atleten"; }

    @GetMapping("/events")
    public String showEventsPage() { return "events"; }

    @GetMapping("/events/{id}/atleten")
    public String showEventAtletenPage() { return "event-atleten"; }

    @GetMapping("/admin/events")
    public String showAdminEventsPage() { return "admin-events"; }
}