package br.com.horadaboia.service;

import br.com.horadaboia.exception.RequisicaoInvalidaException;

/** Normalização e validação de telefone brasileiro (DDD + 8 ou 9 dígitos, com ou sem o prefixo 55). */
public final class Telefone {

    private Telefone() {
    }

    /** Só dígitos, sem o DDI 55. Não valida: serve também para telefones antigos, digitados em qualquer formato. */
    public static String somenteDigitos(String texto) {
        String digitos = texto == null ? "" : texto.replaceAll("\\D", "");
        if ((digitos.length() == 12 || digitos.length() == 13) && digitos.startsWith("55")) {
            digitos = digitos.substring(2);
        }
        return digitos;
    }

    /** Devolve os dígitos do telefone ou lança 400 se não for um número brasileiro válido. */
    public static String validar(String texto) {
        String d = somenteDigitos(texto);
        boolean tamanhoOk = d.length() == 10 || d.length() == 11;
        boolean dddOk = tamanhoOk && d.charAt(0) != '0' && d.charAt(1) != '0';
        boolean nonoDigitoOk = tamanhoOk && (d.length() == 10 || d.charAt(2) == '9');
        if (!dddOk || !nonoDigitoOk) {
            throw new RequisicaoInvalidaException("Telefone inválido. Informe o DDD e o número, por exemplo (83) 99999-0000.");
        }
        return d;
    }

    /** (83) 99999-0000 ou (83) 3333-0000. Entrada: dígitos já validados. */
    public static String formatar(String digitos) {
        int corte = digitos.length() - 4;
        return "(" + digitos.substring(0, 2) + ") " + digitos.substring(2, corte) + "-" + digitos.substring(corte);
    }
}
