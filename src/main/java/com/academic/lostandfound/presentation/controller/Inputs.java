package com.academic.lostandfound.presentation.controller;
public final class Inputs {
    private Inputs() {}
    public static String text(String value,String field,int max) {
        if(value==null || value.isBlank() || value.trim().length()>max) throw new IllegalArgumentException(field+" deve ter entre 1 e "+max+" caracteres.");
        return value.trim();
    }
    public static String image(String value) {
        if(value==null || value.isBlank()) return null;
        if(value.length()>1500000 || !value.matches("(?s)^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+$")) throw new IllegalArgumentException("Selecione uma imagem JPEG, PNG ou WebP de até 1 MB.");
        return value;
    }
}
