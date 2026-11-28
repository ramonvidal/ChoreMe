# Teste no celular (uns 15 minutos)

O que os testes automáticos não conseguem ver: toques, arrastos, o mapa, animação e o widget.
Para cada item, faça o que está em **Faça** e veja se acontece o que está em **Esperado**.
Me mande só os números que deram errado, com uma frase (e um print, se der).

**Antes:** instale a versão mais nova (0.184 ou depois) pela página de releases do GitHub
ou pela atualização dentro do app. Em Ajustes, deixe "Casa animada" ligada.

## Casa

1. **Faça:** abra a Casa e fique olhando a casinha por 30 segundos.
   **Esperado:** nuvens andando, fumaça subindo, coqueiro balançando, e algum bicho ou
   acontecimento aparece (passarinho, gato, beija-flor, avião, lagartixa...).
2. **Faça:** toque na casinha.
   **Esperado:** aparece um bicho na hora (gato, passarinho ou lagartixa). Não abre a previsão.
3. **Faça:** toque no texto do clima, embaixo da casinha.
   **Esperado:** abre a previsão do dia.
4. **Faça:** arraste a tela para o lado (Hoje → Semana) e volte.
   **Esperado:** troca de sub-aba suavemente, sem travar.
5. **Faça:** em "Pra você hoje", toque em **Feito** numa tarefa.
   **Esperado:** confete na casinha (fogos, se era a última do dia) e uma barra embaixo com
   **Desfazer**. Toque em Desfazer: a tarefa volta.
6. **Faça:** toque em **Agenda ›** (ao lado de "O dia").
   **Esperado:** vai para a aba Agenda.
7. **Faça:** botão **Adicionar** → "Novo compromisso".
   **Esperado:** vai para a Agenda com o formulário de novo compromisso já aberto.
8. **Olhe:** embaixo do botão Adicionar, aparece uma caixinha branca?
   **Esperado:** não.

## Corres e Cômodos

9. **Faça:** toque em **Feito** numa tarefa sua.
   **Esperado:** barra com **Desfazer**; ao desfazer, a tarefa volta como estava.
10. **Faça:** arraste um cartão de tarefa para o lado.
    **Esperado:** a ação do cartão (feito ou pegar). Diga se a tela trocou para Cômodos sem
    querer.
11. **Faça:** toque no **⋮** de um cartão.
    **Esperado:** abre o menu com Lembrar, Quem faz e Editar.
12. **Faça:** arraste da sub-aba Corres para Cômodos e marque uma tarefa de cômodo como feita.
    **Esperado:** funciona e oferece **Desfazer**.

## Agenda

13. **Faça:** abra a aba Agenda; se pedir permissão de calendário, aceite.
    **Esperado:** aparecem seus compromissos; "Mês" mostra o calendário do mês.
14. **Faça:** crie um compromisso com alerta.
    **Esperado:** ele aparece na Agenda e no calendário do Google do celular.

## Feira

15. **Faça:** segure o dedo num item da lista e marque "Urgente".
    **Esperado:** sobe para o topo em vermelho e aparece um cartão vermelho na Casa.
16. **Faça:** marque esse item como comprado.
    **Esperado:** sai da lista e deixa de ser urgente.

## Família e Mapa

17. **Faça:** na Família, toque na sub-aba **Mapa**.
    **Esperado:** o mapa fica embaixo da barra Galera | Mapa, sem cobri-la.
18. **Faça:** mexa e dê zoom no mapa; depois arraste para o lado.
    **Esperado:** o mapa se mexe (não troca de sub-aba). Volte tocando em "Galera".
19. **Faça:** na Família → Mapa, toque em **Tô indo pra casa**.
    **Esperado:** em outro celular da família chega o aviso, e na Casa dele uma pessoinha na sua
    cor sobe o caminho até a porta.
20. **Faça:** na Casa, se aparecer "Primeiros passos", toque em "Salvar a casa".
    **Esperado:** abre a Família já na sub-aba Mapa.

## Widget

21. **Faça:** ponha o widget do Nos Corre! na tela inicial e toque no visto ao lado de uma tarefa.
    **Esperado:** a tarefa some do widget e aparece como feita no app, sem abrir o app.
22. **Faça:** toque em "Acabou…" no widget.
    **Esperado:** abre a Feira.

## Com um segundo celular (se der)

23. **Faça:** uma criança marca uma tarefa como feita.
    **Esperado:** no celular do responsável aparece "Esperando o OK"; **Aprovar** funciona e
    oferece **Desfazer**.
24. **Faça:** deixe o app fechado e peça para alguém pôr um item na Feira.
    **Esperado:** chega aviso em segundos (se o ntfy estiver instalado), ou em alguns minutos.

## Depois

25. **Olhe:** depois de um dia normal de uso, a bateria gasta pelo Nos Corre! (Ajustes do
    Android → Bateria) parece razoável?
