package academy.config;

import academy.model.Affine;
import academy.model.Func;
import java.util.ArrayList;
import java.util.List;

public final class ArgsParser {
    private ArgsParser() {}

    public static List<Affine> parseAffineParams(String s) {
        if (s == null || s.isBlank()) return List.of();
        List<Affine> list = new ArrayList<>();
        for (String group : s.split("/")) {
            String[] parts = group.split(",");
            if (parts.length != 6) {
                throw new IllegalArgumentException("Неверный формат affine-параметров: " + group);
            }
            double a = Double.parseDouble(parts[0].trim());
            double b = Double.parseDouble(parts[1].trim());
            double c = Double.parseDouble(parts[2].trim());
            double d = Double.parseDouble(parts[3].trim());
            double e = Double.parseDouble(parts[4].trim());
            double f = Double.parseDouble(parts[5].trim());
            list.add(new Affine(a, b, c, d, e, f));
        }
        return list;
    }

    public static List<Func> parseFunctions(String s) {
        if (s == null || s.isBlank()) return List.of();
        List<Func> list = new ArrayList<>();
        for (String part : s.split(",")) {
            if (part.isBlank()) continue;
            String[] nv = part.split(":");
            if (nv.length != 2) {
                throw new IllegalArgumentException("Неверный формат функции: " + part);
            }
            String name = nv[0].trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Имя функции не может быть пустым: " + part);
            }
            double weight = Double.parseDouble(nv[1].trim());
            list.add(new Func(name, weight));
        }
        return list;
    }
}
