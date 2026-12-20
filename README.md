# Atlas Flame Max Smart TV (Philco / Android)

Repositório oficial de sincronização do ecossistema **Atlas Flame** (v11, v25/v26 EvoLoop, testes, benchmarks e scripts de deploy).

- **URL do repositório:** https://github.com/gabrielpimentel448-dot/atlas-flame-max-smart-tv-philco-android
- **Status atual:** sincronizado em `main` (`f10b5ff`) — veja [SYNC_STATUS.md](./SYNC_STATUS.md)
- **Estrutura:** `src/`, `src/atlasflame_v11/`, `src/v26/`, `tests/`, `deploy/`
- **APK Android TV:** o workflow [Build Android TV APK](./.github/workflows/build-android-tv-apk.yml) compila o app em `src/v26/android-tv-app/` e publica `app-debug.apk` como artefato do GitHub Actions.
- **Versão 1.1:** inclui booster de legendas por Serviço de Acessibilidade opcional. O usuário precisa ativá-lo manualmente nas configurações do Android TV. Ele formata texto visível como legenda sobreposta; tradução ainda não está integrada e, por enquanto, o texto é repassado sem tradução.

Para compilar localmente, use JDK 17, Android SDK (plataforma 35) e Gradle 8.9:

```sh
cd src/v26/android-tv-app
gradle assembleDebug
```

O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`. O workflow também pode ser iniciado manualmente pela aba **Actions**.
