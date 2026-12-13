{
  # RUBY keyboard (rubyboard) development environment (Nix flake).
  # Why: the Android build needs a pinned JDK, Gradle and Android SDK; nixpkgs is pinned to the same
  # revision as rubychat so the SDK already in the Nix store is reused instead of downloaded again.
  #
  # RUBY klavye (rubyboard) geliştirme ortamı (Nix flake).
  # Neden: Android derlemesi sabit bir JDK, Gradle ve Android SDK ister; nixpkgs rubychat ile aynı
  # sürüme sabitlendi ki Nix deposundaki SDK yeniden indirilmeden kullanılsın.
  #
  # Usage / Kullanım:
  #   nix develop                                   -> shell / kabuk
  #   nix develop -c ./gradlew :app:assembleDebug   -> debug APK
  description = "RUBY klavye (rubyboard): Kotlin + Jetpack Compose Android keyboard";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/2786a2a72088ecf32aea5b3ec52099e6a7cff78f";

  outputs = { self, nixpkgs }:
    let
      sistem = "x86_64-linux";
      pkgs = import nixpkgs {
        system = sistem;
        config = { allowUnfree = true; android_sdk.accept_license = true; };
      };
      android = pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "36" "37" "37.1" ];
        buildToolsVersions = [ "36.0.0" "35.0.0" ];
      };
      sdk = "${android.androidsdk}/libexec/android-sdk";
    in {
      devShells.${sistem}.default = pkgs.mkShell {
        nativeBuildInputs = with pkgs; [ jdk21 gradle android.androidsdk gh jq ];
        ANDROID_HOME = sdk;
        ANDROID_SDK_ROOT = sdk;
        JAVA_HOME = "${pkgs.jdk21}";
        shellHook = ''
          # Gradle's downloaded aapt2 may not run outside FHS; use the SDK's one.
          # Gradle'ın indirdiği aapt2 FHS dışında çalışmayabilir; SDK'nınkini kullan.
          export GRADLE_OPTS="-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdk}/build-tools/36.0.0/aapt2"
        '';
      };
    };
}
