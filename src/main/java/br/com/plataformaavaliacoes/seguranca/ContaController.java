package br.com.plataformaavaliacoes.seguranca;

import java.time.Clock;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.plataformaavaliacoes.compartilhado.MensagensDeValidacao;
import br.com.plataformaavaliacoes.usuario.SenhaService;
import br.com.plataformaavaliacoes.usuario.TrocaDeSenhaForm;
import br.com.plataformaavaliacoes.usuario.TrocaDeSenhaRecusadaException;
import br.com.plataformaavaliacoes.usuario.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping(TrocaDeSenhaObrigatoriaFilter.ROTA_TROCA_DE_SENHA)
class ContaController {

    private final SenhaService senhaService;
    private final AutenticacaoProgramatica autenticacaoProgramatica;
    private final Clock clock;

    ContaController(SenhaService senhaService, AutenticacaoProgramatica autenticacaoProgramatica, Clock clock) {
        this.senhaService = senhaService;
        this.autenticacaoProgramatica = autenticacaoProgramatica;
        this.clock = clock;
    }

    @GetMapping
    String formulario() {
        return "conta/senha";
    }

    @PostMapping
    String trocar(@AuthenticationPrincipal UsuarioAutenticado usuarioLogado,
            @Valid @ModelAttribute("form") TrocaDeSenhaForm form, BindingResult validacao, Model model,
            HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirect) {
        if (validacao.hasErrors()) {
            model.addAttribute("erros", MensagensDeValidacao.de(validacao));
            return "conta/senha";
        }
        Usuario atualizado;
        try {
            atualizado = senhaService.trocar(usuarioLogado.getId(), form.senhaAtual(), form.senha());
        } catch (TrocaDeSenhaRecusadaException e) {
            model.addAttribute("erros", List.of(e.getMessage()));
            return "conta/senha";
        }
        // Atualiza o usuário da sessão (remove a obrigação de troca) e renova o id da sessão
        autenticacaoProgramatica.autenticar(UsuarioAutenticado.de(atualizado, clock.instant()), request, response);
        redirect.addFlashAttribute("sucesso", "Senha alterada com sucesso.");
        return "redirect:/";
    }
}
