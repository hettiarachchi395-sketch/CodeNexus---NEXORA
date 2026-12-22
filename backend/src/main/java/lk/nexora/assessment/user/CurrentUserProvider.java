package lk.nexora.assessment.user;

/**
 * The only place the Assessment module asks "who is using the app?".
 * When real login is ready, replace the demo and no-login versions with one that reads it.
 */
public interface CurrentUserProvider {
    CurrentUser get();
}
