{ pkgs ? import <nixpkgs> { } }:

let
  fhs = pkgs.buildFHSEnv {
    name = "wonderful-manager-fhs";
    targetPkgs = p: with p; [
      jdk17
      zlib
      ncurses5
      stdenv.cc.cc.lib
      glibc
      git
      curl
      unzip
      which
    ];
    profile = ''
      export JAVA_HOME=${pkgs.jdk17}/lib/openjdk
      export ANDROID_HOME=$HOME/Android/Sdk
      export ANDROID_SDK_ROOT=$HOME/Android/Sdk
      export PATH=$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH
    '';
    runScript = "bash";
  };
in
pkgs.mkShell {
  packages = [ fhs ];
  shellHook = ''
    export WONDERFUL_MGR_FHS=${fhs}/bin/wonderful-manager-fhs
  '';
}
