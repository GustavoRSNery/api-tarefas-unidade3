// Tela basica para exercitar a API de tarefas (v1 e v2) sem precisar de Postman.
// Regra de seguranca: todo dado vindo da API ou do usuario entra na pagina via textContent,
// nunca via innerHTML.
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const estado = {
    versao: lerPreferencia('versao', 'v2'),
    pagina: 0,
    totalPaginas: 1,
    itens: new Map(), // id -> tarefa, para preencher o formulario ao editar
  };

  // ---------- HTTP: fetch com registro no painel "HTTP" ----------

  async function chamar(metodo, caminho, corpo) {
    const inicio = performance.now();
    const opcoes = { method: metodo, headers: { Accept: 'application/json' } };
    if (corpo !== undefined) {
      opcoes.headers['Content-Type'] = 'application/json';
      opcoes.body = JSON.stringify(corpo);
    }
    let resposta;
    let dados = null;
    try {
      resposta = await fetch(caminho, opcoes);
      const texto = await resposta.text();
      dados = texto ? JSON.parse(texto) : null;
    } catch (e) {
      registrar(metodo, caminho, corpo, 0, { erro: 'falha de rede: ' + e.message }, inicio, null);
      throw { status: 0, mensagem: 'Nao foi possivel falar com a API.', dica: 'Confira se a aplicacao esta rodando.' };
    }
    registrar(metodo, caminho, corpo, resposta.status, dados, inicio, resposta.headers.get('API-Version'));
    if (!resposta.ok) {
      throw dados || { status: resposta.status, mensagem: 'Erro HTTP ' + resposta.status };
    }
    return dados;
  }

  function registrar(metodo, caminho, corpo, status, dados, inicio, versao) {
    const no = $('tpl-log').content.firstElementChild.cloneNode(true);
    no.querySelector('.metodo').textContent = metodo;
    no.querySelector('.url').textContent = caminho;
    const s = no.querySelector('.status');
    s.textContent = status ? String(status) : 'rede';
    s.classList.add('s' + String(status).charAt(0));
    no.querySelector('.tempo').textContent =
      Math.round(performance.now() - inicio) + ' ms' + (versao ? ' · API-Version ' + versao : '');
    if (corpo !== undefined) no.querySelector('.req').textContent = 'requisicao:\n' + JSON.stringify(corpo, null, 2);
    if (dados !== null) no.querySelector('.res').textContent = 'resposta:\n' + JSON.stringify(dados, null, 2);
    const log = $('log');
    log.prepend(no);
    while (log.children.length > 30) log.lastElementChild.remove();
  }

  // ---------- erros da API: mensagem, dica e campos ----------

  function mostrarErro(e) {
    const caixa = $('erro');
    caixa.replaceChildren();
    const cab = document.createElement('div');
    const cod = document.createElement('span');
    cod.className = 'cod';
    cod.textContent = (e.status || '') + ' ' + (e.codigo || '');
    const msg = document.createElement('strong');
    msg.textContent = ' ' + (e.mensagem || 'Erro inesperado.');
    cab.append(cod, msg);
    caixa.append(cab);
    if (Array.isArray(e.campos) && e.campos.length) {
      const ul = document.createElement('ul');
      e.campos.forEach((c) => {
        const li = document.createElement('li');
        li.textContent = c.campo + ': ' + c.mensagem;
        ul.append(li);
      });
      caixa.append(ul);
    }
    if (e.dica) {
      const dica = document.createElement('div');
      dica.className = 'dica';
      dica.textContent = 'Dica: ' + e.dica;
      caixa.append(dica);
    }
    if (e.rastreio) {
      const r = document.createElement('div');
      r.className = 'muted';
      r.textContent = 'rastreio: ' + e.rastreio;
      caixa.append(r);
    }
    caixa.hidden = false;
  }

  function limparErro() {
    $('erro').hidden = true;
    $('erro').replaceChildren();
  }

  // ---------- listagem ----------

  function base() {
    return '/api/' + estado.versao + '/tarefas';
  }

  async function carregar() {
    try {
      let tarefas;
      if (estado.versao === 'v1') {
        tarefas = await chamar('GET', base());
        $('contagem').textContent = tarefas.length + ' tarefa(s)';
      } else {
        const q = new URLSearchParams({
          pagina: estado.pagina,
          tamanho: $('q-tamanho').value,
          ordenarPor: $('q-ordenar').value,
          direcao: $('q-direcao').value,
        });
        if ($('q-status').value) q.set('status', $('q-status').value);
        if ($('q-prioridade').value) q.set('prioridade', $('q-prioridade').value);
        const pagina = await chamar('GET', base() + '?' + q);
        if (pagina.conteudo.length === 0 && estado.pagina > 0) {
          estado.pagina = Math.max(0, pagina.totalPaginas - 1);
          return carregar();
        }
        tarefas = pagina.conteudo;
        estado.totalPaginas = Math.max(1, pagina.totalPaginas);
        $('contagem').textContent = pagina.totalElementos + ' tarefa(s)';
        $('pagina-info').textContent = 'pagina ' + (pagina.pagina + 1) + ' de ' + estado.totalPaginas;
        $('b-anterior').disabled = pagina.pagina === 0;
        $('b-proxima').disabled = pagina.ultima;
      }
      desenhar(tarefas);
    } catch (e) {
      mostrarErro(e);
    }
  }

  function selo(texto, classe) {
    const s = document.createElement('span');
    s.className = 'selo ' + classe;
    s.textContent = texto;
    return s;
  }

  function desenhar(tarefas) {
    const lista = $('lista');
    lista.replaceChildren();
    estado.itens.clear();
    $('vazio').hidden = tarefas.length > 0;
    tarefas.forEach((t) => {
      estado.itens.set(t.id, t);
      const no = $('tpl-item').content.firstElementChild.cloneNode(true);
      no.dataset.id = t.id;
      if (t.status === 'CONCLUIDA') no.classList.add('concluida');
      no.querySelector('.id').textContent = '#' + t.id;
      no.querySelector('.titulo').textContent = t.titulo;
      const selos = no.querySelector('.selos');
      selos.append(selo(t.status, t.status));
      if (t.prioridade) selos.append(selo(t.prioridade, t.prioridade));
      if (t.atrasada) selos.append(selo('ATRASADA', 'atrasada'));
      no.querySelector('.descricao').textContent = t.descricao || '';
      no.querySelector('.meta').textContent =
        (t.dataLimite ? 'prazo ' + t.dataLimite + ' · ' : '') + 'atualizada ' + formatarData(t.atualizadaEm);
      const concluir = no.querySelector('.b-concluir');
      concluir.disabled = t.status === 'CONCLUIDA';
      lista.append(no);
    });
  }

  function formatarData(iso) {
    if (!iso) return '';
    return iso.replace('T', ' ').slice(0, 16);
  }

  // ---------- formulario: criar / editar ----------

  function lerFormulario() {
    const corpo = {
      titulo: $('f-titulo').value,
      descricao: $('f-descricao').value || null,
      status: $('f-status').value,
      dataLimite: $('f-data').value || null,
    };
    if (estado.versao === 'v2' && $('f-prioridade').value) {
      corpo.prioridade = $('f-prioridade').value;
    }
    return corpo;
  }

  function editar(t) {
    $('f-id').value = t.id;
    $('f-titulo').value = t.titulo;
    $('f-descricao').value = t.descricao || '';
    $('f-status').value = t.status;
    $('f-prioridade').value = t.prioridade || '';
    $('f-data').value = t.dataLimite || '';
    $('form-titulo').textContent = 'Editar tarefa #' + t.id;
    $('b-salvar').textContent = 'Salvar';
    $('b-cancelar').hidden = false;
    limparErro();
    $('f-titulo').focus();
  }

  function limparFormulario() {
    $('form').reset();
    $('f-id').value = '';
    $('form-titulo').textContent = 'Nova tarefa';
    $('b-salvar').textContent = 'Criar';
    $('b-cancelar').hidden = true;
  }

  $('form').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    limparErro();
    const id = $('f-id').value;
    try {
      if (id) {
        await chamar('PUT', base() + '/' + id, lerFormulario());
      } else {
        await chamar('POST', base(), lerFormulario());
      }
      limparFormulario();
      await carregar();
    } catch (e) {
      mostrarErro(e);
    }
  });

  $('b-cancelar').addEventListener('click', () => { limparFormulario(); limparErro(); });

  // ---------- acoes por item (delegacao de eventos) ----------

  $('lista').addEventListener('click', async (ev) => {
    const botao = ev.target.closest('button');
    if (!botao) return;
    const id = Number(botao.closest('.item').dataset.id);
    const t = estado.itens.get(id);
    limparErro();
    try {
      if (botao.classList.contains('b-editar')) {
        editar(t);
        return;
      }
      if (botao.classList.contains('b-concluir')) {
        await chamar('PATCH', '/api/v2/tarefas/' + id + '/status', { status: 'CONCLUIDA' });
      } else if (botao.classList.contains('b-excluir')) {
        await chamar('DELETE', base() + '/' + id);
        if ($('f-id').value === String(id)) limparFormulario();
      }
      await carregar();
    } catch (e) {
      mostrarErro(e);
    }
  });

  // ---------- versao, filtros e paginacao ----------

  function aplicarVersao(v) {
    estado.versao = v;
    estado.pagina = 0;
    guardarPreferencia('versao', v);
    document.body.classList.toggle('v1', v === 'v1');
    document.querySelectorAll('.seg').forEach((b) => b.setAttribute('aria-checked', String(b.dataset.versao === v)));
    limparFormulario();
    limparErro();
    carregar();
  }

  document.querySelectorAll('.seg').forEach((b) => b.addEventListener('click', () => aplicarVersao(b.dataset.versao)));
  ['q-status', 'q-prioridade', 'q-ordenar', 'q-direcao', 'q-tamanho'].forEach((id) =>
    $(id).addEventListener('change', () => { estado.pagina = 0; carregar(); }));
  $('b-anterior').addEventListener('click', () => { estado.pagina = Math.max(0, estado.pagina - 1); carregar(); });
  $('b-proxima').addEventListener('click', () => { estado.pagina += 1; carregar(); });
  $('b-recarregar').addEventListener('click', carregar);
  $('b-limpar').addEventListener('click', () => $('log').replaceChildren());

  // ---------- preferencia local (so conveniencia; falha silenciosa) ----------

  function lerPreferencia(chave, padrao) {
    try { return localStorage.getItem('tarefas.' + chave) || padrao; } catch (e) { return padrao; }
  }
  function guardarPreferencia(chave, valor) {
    try { localStorage.setItem('tarefas.' + chave, valor); } catch (e) { /* sem armazenamento: ignora */ }
  }

  aplicarVersao(estado.versao === 'v1' ? 'v1' : 'v2');
})();
