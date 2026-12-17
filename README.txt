PRIMEWORLD RTP — Paper 1.16.5 / Java 8

Build:
  mvn clean package

The output JAR is:
  target/PrimeWorldRTP.jar

GitHub Actions:
  Push these files to the repository's main branch, or run the
  "Build PrimeWorldRTP" workflow manually. Download the artifact
  named "PrimeWorldRTP" from the workflow run.

Commands:
  /primeworldrtp          opens the plugin's own menu
  /primeworldrtp near     NEAR teleport
  /primeworldrtp close    CLOSE teleport
  /primeworldrtp far      FAR teleport

If DeluxeMenus already owns /rtp, keep its menu and let its buttons
run /primeworldrtp near, /primeworldrtp close, /primeworldrtp far.
