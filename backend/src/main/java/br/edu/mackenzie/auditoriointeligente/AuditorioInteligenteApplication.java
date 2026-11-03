package br.edu.mackenzie.auditoriointeligente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class AuditorioInteligenteApplication {

    /**
     * Datas e horários das sessões são cadastrados no horário de São Paulo (sem fuso no banco).
     * O servidor do Render roda em UTC: sem esta linha, "agora" lá fica 3 horas adiantado e
     * regras como "a sessão já começou?" e o status "Ocupado" erram.
     */
    public static final String FUSO_HORARIO = "America/Sao_Paulo";

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone(FUSO_HORARIO));
        SpringApplication.run(AuditorioInteligenteApplication.class, args);
    }
}
