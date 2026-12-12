# EcoEnergia

Mini-projeto coletivo de Programação de Dispositivos Móveis — Universidade da Beira Interior.

Aplicação Android para registar consumos energéticos, estimar custos e emissões de carbono, definir metas e partilhar dúvidas e sugestões sobre poupança energética.

## Instalação e configuração

1. Abrir a raiz do projeto no Android Studio com o Android SDK 37 e JDK 25 para o Gradle. A app exige Android API 29 ou superior e usa Java 11, Android Gradle Plugin 9.4.1 e Gradle Wrapper 9.6.0. O catálogo `gradle/libs.versions.toml` fixa as versões das bibliotecas, incluindo Google Services 4.6.0 e Firebase BoM 35.2.0.
2. Para avaliar com os dados do grupo, solicitar pelo canal reservado a configuração Android do Firebase e o acesso autorizado a uma conta de teste. Para uma instalação independente, configurar um projeto Firebase e registar a app Android com o identificador `com.example.ecoenergia`.
3. Colocar o `google-services.json` do projeto autorizado na pasta `app/` local. Manter a configuração local, as credenciais e as chaves de assinatura fora do repositório.
4. Numa instalação independente, ativar Authentication por email e palavra-passe e criar a base Cloud Firestore Standard `(default)`. Publicar o conteúdo de `firestore.rules` na secção **Firestore → Regras**. As coleções surgem durante a utilização da app.
5. Sincronizar o Gradle e executar no Android Studio num dispositivo ou emulador com Internet. O Android Studio identifica a localização do Android SDK. Se necessário, defini-la num `local.properties` local. No Windows, o comando `gradlew.bat :app:assembleDebug` gera o APK de debug.

## Funcionalidades

- Autenticação Firebase e perfil privado da conta.
- Equipamentos reutilizáveis (nome, categoria e potência); consumos estimados a partir da potência e duração ou introdução direta de kWh.
- Histórico online com consulta, edição, eliminação, pesquisa por equipamento e categoria, filtros e gráficos por período.
- Custo estimado, emissões, comparação com um automóvel e comparação com o mesmo período do mês anterior.
- Definições do preço por kWh e fator de emissão; persistência no Firestore.
- Três metas mensais: limite em kWh, redução face ao mês anterior e orçamento em euros. O orçamento usa o preço guardado ao definir a meta. Podem ser editadas durante o mês atual (calendário UTC para metas, coerente com as regras do servidor); o mês tem de terminar e conter registos para receber a recompensa. Uma meta de redução exige consumos no mês anterior e uma percentagem superior a 0% e inferior a 100%. Os valores representam apenas o consumo registado, não a totalidade medida da habitação.
- Quinze dicas, selecionadas pelo nome ou categoria do equipamento e ordenadas pelo consumo relacionado. Onde existem dados do mês atual, apresenta-se um cenário ilustrativo de poupança de 10% desse consumo, não uma promessa de poupança.
- Pontos Verdes: 25 por dica confirmada pelo utilizador, 50 por meta mensal cumprida segundo os dados registados. Uma conquista tem um ID estável e é gravada numa transação com o incremento de pontos para impedir duplicações. Medalhas aos 50, 200, 500 e 1000 pontos. Os pontos não são gastos.
- Comunidade: criação, pesquisa e filtro de publicações, respostas, gostos, edição/eliminação de publicações e comentários próprios, denúncias e indicação da medalha do autor. A pesquisa abrange as 100 publicações mais recentes; são apresentadas até 100 respostas mais recentes por publicação. A medalha corresponde ao momento em que a publicação/resposta foi criada. Não há chat privado, fotografias ou ranking.

## Organização do código e dos dados

A organização segue a abordagem de Activities, Intents, interfaces XML e eventos Java utilizada nas aulas. View Binding liga as Activities aos componentes XML. O modelo e a lógica de negócio estão em `model/`, as interfaces em `res/layout/`, os controladores nas Activities e a View personalizada dos gráficos em `view/`. A comunicação com Firebase é assíncrona; as transações são usadas para operações que exigem consistência.

No Firestore:

- `users/{uid}`: nome, email, data de criação, preço, fator de emissão, pontos e última conquista (quando aplicável).
- `users/{uid}/equipamentos/{id}`: dados de cada equipamento.
- `users/{uid}/consumos/{id}`: registos, incluindo valores históricos da potência e duração, quando aplicável.
- `users/{uid}/metas/{aaaa-MM_tipo}`: metas mensais.
- `users/{uid}/conquistas/{id}`: recompensas imutáveis e respetivas datas.
- `users/{uid}/denuncias/{postId}`: denúncia privada por utilizador e publicação. O administrador pode consultar as denúncias na consola (subcoleção `denuncias`).
- `posts/{id}`: conteúdo partilhado com contas autenticadas; nome, UID e medalha do autor, título, texto, categoria e data.
- `posts/{id}/comments/{id}` e `posts/{id}/likes/{uid}`: respostas e gostos.

As regras limitam o acesso aos dados privados ao UID autenticado; os dados do fórum são partilhados apenas com utilizadores autenticados. Os campos do autor e da medalha são verificados pelas regras aquando da publicação. Um utilizador só pode editar/eliminar o seu conteúdo, e cada gosto usa o seu UID como ID. A eliminação de uma publicação remove o conteúdo público e impede a leitura das respetivas respostas/gostos; as subcoleções não são eliminadas fisicamente e podem ser limpas pelo administrador. As denúncias não eliminam automaticamente conteúdo; exigem revisão humana. A aplicação não guarda palavras-passe no Firestore.

**Limitação:** a atribuição de pontos por redução é calculada no cliente a partir de consumos introduzidos manualmente. As regras validam valores de pontos fixos, unicidade, existência e período das metas, mas não conseguem recalcular todos os registos do mês nem provar que uma dica foi aplicada. Um cliente modificado pode contornar a verificação de elegibilidade da aplicação. Para recompensas com valor real seria necessária validação confiável no servidor e, idealmente, medições verificadas. Não são atribuídas recompensas monetárias.

## Testes

Para verificar a aplicação sem dados prévios, registar duas contas de teste no Firebase autorizado e usar os valores de exemplo abaixo. Para consultar registos existentes do grupo, usar a conta de teste facultada pelo canal reservado.

Os testes unitários estão em `app/src/test/java/com/example/ecoenergia/`. Executar `gradlew.bat :app:testDebugUnitTest` (Windows) ou `bash ./gradlew :app:testDebugUnitTest` (Linux/macOS). Num dispositivo ligado, `gradlew.bat :app:connectedDebugAndroidTest` executa o teste de instalação que confirma o identificador da app.

Os testes de regressão cobrem os cálculos de consumo, custo e emissões, o histórico, a precisão das definições, os rótulos do gráfico para consumos pequenos, as metas, as recomendações e os pontos. O comando `gradlew.bat :app:lintDebug` executa a análise Android Lint.

Verificações manuais para a entrega:

1. Registar uma conta e confirmar a criação em Authentication e Firestore; testar login, recuperação da palavra-passe e logout.
2. Adicionar um equipamento de 2000 W e registar 180 minutos: resultado esperado de 6 kWh, 1,26 € e 1,044 kg CO₂ com fatores predefinidos (0,21 €/kWh e 0,174 kg CO₂/kWh). Confirmar a persistência após fechar e reabrir a app e mudar de conta.
3. Editar/eliminar consumos, verificar filtros, gráficos, alterações de preço/fator e estados vazios. Confirmar que uma conta não vê os consumos de outra.
4. Definir os três tipos de objetivos no mês atual; verificar valores, progresso, rejeição de limites inválidos e impossibilidade de receber pontos antes do fim do mês. As metas concluídas exigem registos de meses terminados (ou testes unitários com datas de referência); não alterar a data real nem as regras para simular recompensas.
5. Registar consumos de ar condicionado e verificar dicas específicas; confirmar duas dicas e obter 50 pontos e a medalha Eco Iniciante. Confirmar que uma dica não dá pontos duas vezes, mesmo após logout e novo login.
6. Com duas contas de teste, publicar, responder, gostar/retirar gosto, pesquisar, filtrar e denunciar. Verificar a medalha nas novas interações, a persistência e a proibição de editar/eliminar conteúdo alheio. Eliminar publicação própria e confirmar que desaparece para a segunda conta.
7. Validar regras na consola ou no Firestore Emulator: leitura sem autenticação negada; acesso privado alheio negado; alterações arbitrárias de pontos negadas; recompensas duplicadas negadas; publicação com autor/medalha falsos negada; gostos em nome de terceiros negados; acesso a respostas de publicação eliminada negado; denúncias privadas.
8. Testar operações sem Internet e recuperar a ligação. Testar emulador e dispositivo real, rotação e barras de sistema.

## Limitações e trabalho futuro

Consumos manuais, potência variável, fatores de custo/carbono ilustrativos e estimativas dependentes dos registos. Sem integração com contadores físicos, sem perfil público dedicado, sem alertas nem notificações. Estas últimas funcionalidades foram adiadas pelo grupo. Antes da entrega, confirmar a publicação das regras e validar os fluxos com o Firebase do grupo. O relatório final deve indicar os resultados obtidos e os contributos reais de cada elemento.

## Referências

- Android: https://developer.android.com/guide/components/activities/intro-activities
- View Binding: https://developer.android.com/topic/libraries/view-binding
- Firebase Android: https://firebase.google.com/docs/android/setup
- Firebase Authentication: https://firebase.google.com/docs/auth/android/password-auth
- Firestore: https://firebase.google.com/docs/firestore
- Transações: https://firebase.google.com/docs/firestore/manage-data/transactions
- Regras: https://firebase.google.com/docs/firestore/security/rules-conditions
- Limites gratuitos: https://firebase.google.com/docs/firestore/quotas
- Materiais laboratoriais disponibilizados pelo docente (UBI, PDM): exemplos Java/XML de Activities, Intents, eventos e DBHelper.
