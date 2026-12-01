package org.example.grupo_5_praticaatdd.af;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("af")
class DemoAprendizagem implements ApplicationRunner {
    private final JdbcClient banco;
    private final String senha;

    DemoAprendizagem(JdbcClient banco, @Value("${af.demo.senha}") String senha) {
        this.banco = banco;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        conta("ana", "Ana Demo", "COLABORADOR");
        conta("bruno", "Bruno Demo", "COLABORADOR");
        conta("gestor", "Gestor Demo", "GESTOR");
        curso("Comunicação Clara");
        curso("Feedback e Escuta Ativa");
        curso("Apresentações Eficazes");
    }

    private void conta(String login, String nome, String perfil) {
        if (banco.sql("select login from af_contas where login = ?").param(login).query(String.class)
                .optional().isPresent()) {
            return;
        }
        Long alunoId = perfil.equals("COLABORADOR")
                ? banco.sql("insert into alunos(nome, plano, cursos_adicionais) values (?, 'Basico', 0) returning id")
                        .param(nome).query(Long.class).single()
                : null;
        banco.sql("insert into af_contas(login, nome, perfil, senha_hash, aluno_id) values (?, ?, ?, ?, ?)")
                .param(login).param(nome).param(perfil).param(new BCryptPasswordEncoder().encode(senha))
                .param(alunoId).update();
    }

    private void curso(String nome) {
        banco.sql("insert into cursos(nome) select ? where not exists(select 1 from cursos where nome = ?)")
                .param(nome).param(nome).update();
    }
}
