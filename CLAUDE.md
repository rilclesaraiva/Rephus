# CLAUDE.md

Lido no início de cada sessão. Em conflito entre uma instrução antiga do chat e este
arquivo, vale este arquivo. Decisão nova que mude algo aqui entra neste arquivo no
mesmo commit. Segue o documento de estrutura de 20/11/2026.

## Projeto
Rephus — gerenciador de vida que insiste até a pessoa começar. Para quem só age com pressão de fora.
- Tipo: público · Público-alvo: global
- Nome nos arquivos: `rephus` (ex: rephus_v1.2.0.apk; título da Release: "Rephus v1.2.0")

## Mantenedor
- Nome: rilclesaraiva · Contato: saraivarilcle@gmail.com
- Apoio: https://buymeacoffee.com/saraivarilcle · Licença: GPL-3.0
- País (assinatura, `C=`): BR
- Segredos ficam em: Google Drive (pasta privada)

## Stack
- Stack: Kotlin 2.4.21 + Jetpack Compose · AGP 9.5.3 · Gradle 9.6.0 · minSdk 26
- Build: `./gradlew assembleRelease` · Testes: `./gradlew testDebugUnitTest`
- Mapa: core, data, features → `app/src/main/java/com/rephus/app/`; `server/mcp-test/` é o servidor do contrato v2 (nome histórico; Cloudflare Worker + D1), fora do app e do build Android. Ele é publicado a partir da cópia `rilclesaraiva/rephus-mcp-test` (o Cloudflare reconstrói a cada push lá): depois de mudar `server/mcp-test/`, copiar os arquivos para essa cópia e dar push
- Versão: `APP_VERSION` em `gradle.properties` (versionCode = MAJOR*10000 + MINOR*100 + PATCH, nunca desce)
- Versionamento: SemVer (o número é calculado pelo [Unreleased], nunca escolhido)
- Release: `./gradlew assembleRelease` → APK
- Pacote (Android): `com.rephus.app`, fixo · R8 ativo no release (sem ofuscação), nunca desligar
- Ícone: `app/src/main/res/drawable/ic_launcher_foreground.xml` (Sísifo empurrando a rocha até o topo), só muda se o mantenedor pedir
- Ajustes: tela inicial só com as categorias (Aparência, Lembretes, Cuidar de mim, MAGI, Sistema) + bloco Sobre ("Sobre o Rephus"). Toda opção mora numa categoria; se nenhuma serve, perguntar. Sistema tem modo offline (bloqueia toda rede), atualizações, backup/restaurar em .zip (formato `BACKUP_FORMAT`, nunca leva a chave do MAGI; arquivo novo de dados entra em `DATA_PREFS`/`Backup`) e "Apagar meus dados". Desenho aprovado em 20/12/2026.
- Atualizações: sim, via Releases públicas. Consulta ao abrir e no máximo a cada 10 min ao voltar, com ETag; "Agora não" só na sessão; sino adia 1 semana / 1 mês ou pula a versão. Em Sistema → Atualizações: "Verificar atualizações" e "Avisos de atualização".

## Arquitetura
Um módulo `app`. `MainActivity` é a entrada e faz a navegação entre features por estado, sem biblioteca de navegação.

## Regras de estrutura
- Feature não importa outra feature; o compartilhado sobe para core/data.
- Navegação entre features passa pela entrada (rotas registradas lá).
- Banco, APIs e arquivos só via data. Core sem regra de negócio.
- Seguir as convenções da stack. Nenhuma dependência nova sem justificar; antes de
  usar uma versão nova, conferir na documentação oficial que ela existe e o que exige.
- Dados da pessoa já guardados: mudança de formato sempre com migração escrita e
  testada; nunca apagar dados para "começar limpo".

## Limites do produto (não mudam)
- Sem conta. As tarefas ficam no aparelho (`allowBackup=false`); só se a pessoa parear em Ajustes → Claude (opcional, desligado por padrão) uma cópia dos campos não privados vai ao servidor do mantenedor (nunca recado, voz, obstáculo nem plano). Só o texto da decisão que a pessoa manda ao MAGI vai à API configurada por ela, com a chave dela (guardada só no aparelho, nunca no repositório nem no APK).
- Nada de anúncios, analytics ou rastreadores.
- Aprovado em 20/12/2026, implementado só em parte (21/12/2026: pareamento e sincronização das tarefas, marco 3; propostas e ações do Claude ainda não): contrato v2 (`docs/features/magi.md`, seção 13) põe um espelho das tarefas num servidor MCP próprio (Cloudflare Worker + D1), só com o e-mail do mantenedor, para o Claude do app ler e propor/aplicar mudanças. Quando o v2 for implementado, esta seção, `docs/privacy.md` e o README mudam no mesmo commit; até lá vale o texto acima e nada disso pode ser afirmado em README, política ou loja.

## Fluxo de trabalho
- Todo pedido vira tarefa na lista de tarefas da sessão (a ferramenta de tarefas,
  não a memória), antes de começar: um item por pedido, mesmo pequeno. Mensagem com
  6 pedidos = 6 itens. Um item só é marcado como feito quando está feito.
- Antes de dizer que terminou: reler a mensagem original do mantenedor e conferir
  item por item contra a lista. Se a sessão acabar antes, o que ficou pendente vai
  para *Contexto atual* (ou vira issue), para a próxima sessão continuar.
- Uma tarefa por vez, mudanças pequenas. Não refatorar fora do escopo.
- Interface (20/12/2026): tela nova ou refeita, ou mudança visual que não seja mínima, primeiro vira desenho em SVG mostrado ao mantenedor (para visualizar e testar); só se implementa depois do ok. Coisas mínimas/pequenas (cor, texto, espaçamento, um ajuste num componente) dispensam o desenho.
- Tudo direto na `main`: sem branches (`wip/`, `feature/`…) e sem PR. Cada push
  gera o build para vistoria. Se o ambiente exigir commit ao parar, é na `main`.
- Rodar build e testes antes do push quando o ambiente permitir. Se a sessão não
  consegue compilar (ex: nuvem sem SDK ou sem acesso às dependências), o CI é a
  única prova, e a IA diz isso em vez de afirmar que testou.
- Só dizer que terminou quando o CI daquele commit passar no GitHub.
  CI vermelho é corrigido antes de qualquer tarefa nova. Quando falha, o CI posta o
  erro como comentário no commit: `gh api repos/OWNER/REPO/commits/<sha>/comments`.
- Achados de revisão e hipóteses ainda não provadas vão para `ACHADOS.md`, nunca
  para este arquivo; ao provar, anotar ao lado (provado / refutado / corrigido,
  data e commit), sem apagar. Não agir sobre eles sem o mantenedor pedir.
- Registrar toda mudança em [Unreleased] no CHANGELOG.md. Ler só o topo dele (até a
  primeira versão publicada); arquivos de `changelog/` só se o mantenedor perguntar
  sobre uma versão antiga, e só o arquivo dessa versão.
- Preferir remover a acumular: o que não é usado sai.
- Na dúvida, perguntar. Nunca inventar API.
- Bug que a IA não consegue reproduzir: log primeiro, correção depois. Pedir o
  registro (ou criar um modo de registrar) antes de mexer no código; só chamar de
  causa o que o log sustentar, o resto é hipótese e é dito como hipótese. Vale
  perguntar se outro app tem o mesmo sintoma (pode ser do sistema, não do app).
- Bloqueio de segurança do ambiente (proxy, permissão, leitura de credencial) nunca
  é contornado: o passo vai para o CI ou para o mantenedor.

## Release (regra absoluta)
- Só com confirmação explícita do mantenedor citando a versão
  ("confirmo release v1.2.0"), na conversa.
  "Ok", "beleza" ou silêncio não contam.
- A versão é calculada pelo [Unreleased]: só Fixed/Security → PATCH; Added,
  Changed ou Deprecated → MINOR; quebra de compatibilidade → MAJOR. Subir um número
  zera os seguintes (1.8.0 → 1.8.1 / 1.9.0 / 2.0.0). Número pedido fora da regra:
  explicar o número certo e esperar a confirmação com ele.
- Passos após a confirmação: (1) revisão com contexto limpo: um subagente lê só este
  arquivo e o diff desde o último release e aponta falhas; o mantenedor decide se
  corrige antes; o que não for corrigido vai para `ACHADOS.md`. (2) mover
  [Unreleased] para `## [X.Y.Z] - data`. (3) se o CHANGELOG.md passar de 300 linhas,
  mover as versões anteriores (menos a nova) para `changelog/vA-vB.md`, que nunca
  mais muda, e terminar o CHANGELOG.md com `## [Earlier versions]` e o link para
  `changelog/` (o título impede o link de entrar nas notas da Release). (4) subir a
  versão. (5) commit `chore(release): vX.Y.Z` na main.
- Sem confirmação: nada de bump de versão ou mover [Unreleased].
- A IA nunca cria tag nem Release: o commit `chore(release): vX.Y.Z` na main basta,
  e o CI cria a tag e publica quando vê versão nova com seção no CHANGELOG.
- Toda atualização vai para os artefatos do Actions (build para vistoria) e a IA
  avisa com o link da execução do workflow `CI` **daquele commit** (conferir o nome
  do workflow e o commit; nunca a do "pages build and deployment", que também
  aparece na lista quando `docs/` muda). O mantenedor vistoria e só então pede o
  release público.
- Ferramenta temporária de teste ou diagnóstico (registro de log, botão de teste)
  nunca sai em release pública: antes do commit de release ela é removida por
  inteiro, o que gera nova build e nova vistoria.
- Entre a vistoria e o commit de release, só mudam versão e CHANGELOG; mudou código, nova vistoria.

## Segredos
- Nunca commitar chaves, keystores, senhas ou .env.
- Secrets de assinatura (se a plataforma exigir): a IA gera e envia os arquivos direto
  ao mantenedor, sem nunca ler ou exibir o conteúdo. O mantenedor guarda no local
  definido em *Mantenedor*. Nunca no repo, nunca escritos no texto do chat.
- Cadastrar secrets no GitHub é sempre tarefa manual do mantenedor.

## Idioma
- README e CHANGELOG: inglês (global).
- Textos visíveis do app sempre em `res/values` (inglês) e `res/values-pt` (português).

## Projeto público (só se Tipo = público)
- README com a seção de transparência sobre IA (nunca remover) e, no fim, a de
  apoio e contato com os dados de *Mantenedor*.
- No app: nunca citar doação ou pagamento. Só "Quer apoiar o projeto? Entre no
  repositório do projeto" com link para o repo.
- Páginas legais em `docs/` (privacidade, termos, licenças; cookies se houver),
  publicadas no GitHub Pages e linkadas no README e em Sobre → Legal. Sempre abrem
  no navegador: o app não tem telas com esses textos. Biblioteca ou serviço novo →
  `docs/licenses.md` no mesmo commit.
- Coleta nova (SDK, permissão, chamada de rede, cookie) → atualizar a política
  no mesmo commit.
- Nenhuma afirmação sem respaldo: o que README, loja e páginas legais dizem
  precisa ser verdade no código. Na dúvida, não afirmar.
- Projeto pessoal/privado: nada desta seção. Tudo entra quando virar público.

## Decisões mantidas (não propor mudar sem o mantenedor pedir)
- Janelas emergentes (19/12/2026, modelo do BoomListener): só dois tipos. (1) Painel de baixo (`RephusSheet`, `core/Sheet.kt`): é o padrão, para confirmar, perguntar, escolher ou mostrar mais conteúdo; fecha puxando para baixo (sem botão X) e o voltar também desce o painel; nunca passa de 88% da tela. (2) Painel recolhível (`CollapsePanel`): linha que nasce sempre fechada, mostra o título e o que está escolhido, gira a seta e abre as opções logo abaixo; para coisas pequenas (podem ser longas, depende do lugar); o estado não é guardado, sair da tela fecha. Nunca `AlertDialog` nem `DatePickerDialog`. Confirmação usa `ConfirmSheet`.
- Backup/restaurar pausado (20/12/2026): as linhas ficam escondidas em Sistema (`backupPaused`), o código e os testes ficam; voltar só quando o mantenedor pedir.
- Interface (20/12/2026, desenhos aprovados): tema escuro com vermelho como destaque; barra de baixo com 4 abas (Agora, Hoje, Resultados, Menu) só nas telas de topo; botão "+" vermelho em Agora e Hoje; Agora mostra uma coisa só, num cartão; Hoje absorve a lista; o Menu é em blocos arredondados. Telas internas voltam ao Menu.
- MAGI é obrigatório por enquanto, sem modo sem ele (19/12/2026); aprovado em 20/12/2026: quando o v2 for implementado deixa de ser obrigatório (sem chave de API o botão some e o app usa o Claude do app pelo servidor). Contrato v1.1 em `docs/features/magi.md`; o contrato é de outra sessão: não mudar prompts nem regras sem pedir.

## Decisões recusadas (não propor de novo sem o mantenedor pedir)
- Testar a ideia à mão antes de programar (04/12/2026): o mantenedor já tentou.
- Outra pessoa acompanhando/cobrando (04/12/2026): o mantenedor quer só ele e o app.

## Contexto atual
- Foco: aguardando vistoria no aparelho — base: tarefa com hora, primeiro passo e repetição; tela "Agora" com uma coisa só; alarme que volta até "Comecei" ou "Adiar" (com motivo); recado em texto para si mesmo no alarme.
- Sobre refeito igual ao do BoomListener, com a foto do GitHub do mantenedor (23/12/2026). Ícone animado é opcional.
- Ícone: opção 1 (bronze) escolhida; versão com Sísifo musculoso aplicada em 04/12/2026 como provisória.
- Métodos e evidências: `docs/features/methods.md`. Métodos novos entram lá, com fonte e força da evidência.
- Registro de eventos (`events.jsonl`, uma linha por evento) é a base da adaptação: mudar o formato exige migração testada.
- MAGI: fases 1 e 2 e perfis/consulta da 3 feitos (20/12/2026, mantenedor dispensou a vistoria). Contrato v1.1 implementado (20/12/2026), incluindo "sugerir tarefas" (só ao toque, máx. 3). Padrões escolhidos pela IA, aguardando o mantenedor: Anthropic Messages, modelo claude-sonnet-5-5 (editável), respostas no idioma do app, categoria MAGI nos Ajustes.
- Desenho adaptativo combinado: `docs/features/adaptive.md`. Em 05/12/2026 todas as etapas do plano ganharam uma primeira versão (build para vistoria, nada testado em aparelho). Próximo: o que a vistoria pedir; depois interface e ícone definitivos. Clima agora é automático (mantenedor não quer consulta manual). Desenhados e aprovados mas ainda não feitos: avisos "Plano do dia" e "Resumo da noite" (exigem alarmes novos). Nunca escrever problemas pessoais do mantenedor no repositório (é público).
- Contrato v2 aprovado (20/12/2026), nada construído: marcos 1 e 2 passaram em 20/12/2026 com o Worker `server/mcp-test`: login Google no app do Claude e tarefa agendada (permissão "Automático") chamando a ferramenta `ping` do conector. Marco 3 em andamento (20/12/2026): servidor no ar com D1 (espelho das tarefas, pareamento do app por token, `PUT /sync`, ferramentas `ler_tarefas`, `mudou_desde`, `ler_diario`, `escrever_diario`, `ler_registro`); tarefas do app já têm `version` e `updatedAt`. App (21/12/2026, aguardando vistoria): categoria Claude nos Ajustes (desenho aprovado), pareamento por navegador com PKCE e link `rephus://pair`, token no Keystore (prefs `claude`, fora do backup), sincronização com `PUT /sync` ao abrir e após mudança. Pareamento e leitura provados no aparelho em 21/12/2026. Marco 4 (21/12/2026; provado no aparelho: proposta criada pelo Claude, aprovada no app, tarefa criada e o registro mostrou "aprovado"; recusa e conflito "desatualizado" ainda não testados à mão): ferramenta `propor_mudancas` (criar até 3, mover hora/prazo, primeiro passo; sem apagar nem concluir, 13.5), fila no servidor (tabela `proposals`, expira em 48 h), tela "Propostas do Claude" no app (aprovar, recusar, aprovar todas; item cuja tarefa mudou vira "desatualizado"), decisão enviada de volta ao servidor. O desenho aprovado mostrava um cartão "Apagar": ficou de fora porque 13.5 proíbe; falta o campo de motivo da recusa (a recusa vai sem motivo). Marco 6 (21/12/2026): texto da tarefa agendada em `docs/features/claude-schedule.md`; quem cria a tarefa é o mantenedor, no app do Claude (a cada 3 h, 7h-22h, conector Rephus teste, permissão Automático); sem código novo no app. A chave "agir direto" (marco 5) está implementada, desligada por padrão. Cada tela nova (fila de propostas, registro, diário, "Seu perfil", pareamento) vira desenho em SVG antes. Mudanças previstas no app: versão e hora em cada tarefa (migração testada), cliente de sincronização em `data` (respeita o modo offline; token no Keystore, nunca no backup), categoria nos Ajustes, e o aprendizado no aparelho de 13.12. O Flow (GPL-3.0) deve ser citado como inspiração na documentação quando 13.12 entrar.
- Inspirado no TimePlanner (v1tzor, Apache-2.0; só ideias, nenhum código copiado), aprovado em 23/12/2026 e implementado (build 57, aguardando vistoria): duração e tarefa "sem hora" (campos opcionais `durationMin`/`untimed`, tarefas antigas carregam com teste), linha do tempo em Hoje (arrastar move, borda de baixo muda a duração, sem sobrepor), notificação de contagem regressiva enquanto a tarefa roda e dois avisos opcionais (10 min antes, 5 min antes do fim) em Lembretes, metas com prazo + tempo por área + horas em que você começa, em Resultados (`goals_v1`, entra no backup). Tarefa "sem hora" conclui pelos detalhes. Marco 5 implementado em 23/12/2026 (aguardando vistoria): chave "Claude pode agir direto" (desligada por padrão), só mover hora/prazo e primeiro passo vindos com `agir=true` (campo `auto` no payload; criar nunca), aplicados no app após o sync, com antes/depois em `claude_log` e tela "Registro do Claude" para desfazer item ou lote (desfaz campo a campo: valor mudado à mão depois fica, 13.12.1). Liberação por tipo (23/12/2026, aguardando vistoria): tela "Liberar o Claude" em Ajustes → Claude; 10 decisões em 60 dias com 90% de aprovação oferecem liberar "mover" ou "primeiro passo" (criar nunca); dois desfazer em 14 dias suspendem e a contagem recomeça (`Autonomy`, prefs `autonomy`, no backup); o Claude só age direto em tipo liberado. Ainda faltam de 13.12: perfil aprendido, aviso "evite propor", pausa de lembrete, memória com peso, melhor hora. O Flow (GPL-3.0) é citado em `docs/licenses.md`.
- Pausado a pedido do mantenedor (23/12/2026): movimento por sensor para a água. Não falar disso até ele perguntar ou dizer que voltamos.
