package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The book: every page of the manual, in order. The module pages are built from the
 * very same text the mute player reads in the round, so the book can never drift
 * away from the rules the game actually judges.
 */
public final class Handbook {

    public static final class Page {
        public final String title;
        public final String lead;
        public final List<String> lines = new ArrayList<>();

        Page(String title, String lead) {
            this.title = title;
            this.lead = lead;
        }

        Page line(String line) {
            lines.add(line);
            return this;
        }
    }

    private Handbook() {
    }

    public static List<Page> pages() {
        List<Page> pages = new ArrayList<>();

        Page idea = new Page("فكرة اللعبة", "قنبلة لازم تتفك قبل الوقت يخلص، وكل واحد معاه حتة من الحل.");
        idea.line("محدش يقدر يحلها لوحده: الوصّاف بيشوف، صاحب الدليل معاه القواعد، والمنفّذ بينفّذ.");
        idea.line("كل موديول بيسمح بعدد غلطات على قد اختياراته (من غلطة لخمس)، والقنبلة كلها بتسمح بـ٦ غلطات على الأكثر.");
        pages.add(idea);

        Page roles = new Page("الأدوار الستة", "من ٣ لـ٦ لاعبين، وكل لاعب بياخد دور مختلف. الأدوار بتلف كل مرحلة.");
        for (String role : Roles.EVERYONE) {
            roles.line(Roles.title(role) + ": " + Roles.shortJob(role));
        }
        roles.line("لو ٦ لاعبين والمخرب مقفول: أخرسين، والدليل متقسم بينهم — واحد للموديولات الفردية والتاني للزوجية.");
        pages.add(roles);

        pages.add(modulePage(Module.ID_WIRES, "اقرا القواعد بالترتيب: أول واحدة بتتحقق هي الحل."));
        pages.add(modulePage(Module.ID_BUTTON, "لون الزرار والكلمة اللي عليه بيحددوا: تدوس ولا تمسك."));
        pages.add(modulePage(Module.ID_SWITCHES, "الترتيب بيتحسب من اللمبات المنوّرة، مش من رقم ثابت."));
        pages.add(modulePage(Module.ID_SYMBOLS, "أول رمز بيحدد العمود، والعمود بيحدد الترتيب."));
        pages.add(modulePage(Module.ID_MEMORY, "كل جولة بتحفظ تسلسل ألوان، وبتحوّلهم لأرقام من جدول الجولة."));
        pages.add(modulePage(Module.ID_COUNTER, "الرقم بيتحسب من معلومتين، والمنفّذ بيدوس العدد بالظبط."));

        Page surprises = new Page("المفاجآت", "حاجات بتحصل في النص وبتخلي الفريق يتكلم أسرع.");
        surprises.line("النور بيقطع: القنبلة والمعلومات تختفي ثانيتين.");
        surprises.line("تبديل في النص: دورين بيتبدلوا من غير إعلان.");
        surprises.line("الوقت بيسرع: بعد نص الموديولات الساعة بتجري بضعف السرعة.");
        surprises.line("عكس الألوان وتعطيل الأزرار: بيتوقفوا لوحده بعد شوية.");
        pages.add(surprises);

        Page modes = new Page("الأوضاع", "اختار اللي يناسبكم من الشاشة الرئيسية.");
        modes.line("الحملة: ٣٠ مرحلة بتصعب تدريجيًا، وأول مرحلة سهلة للتعليم.");
        modes.line("بلا نهاية: موديولات عشوائية وصعوبة بتزيد.");
        modes.line("مخصص: الوقت والموديولات والغلطات والصعوبة بإيدك، وفيه «وحشي».");
        modes.line("طول الجولة: سريعة ٩٠ ثانية، عادية ٥ دقايق، ماراثون ١٠ دقايق.");
        pages.add(modes);

        Page tips = new Page("نصائح", "حاجات صغيرة بتفرق كتير.");
        for (String tip : Manual.TIPS) {
            tips.line(tip);
        }
        tips.line("مفيش حاجة هنا بتقول الحل: القواعد بس.");
        pages.add(tips);
        return pages;
    }

    /** A module page built from the exact manual the mute player reads in the round. */
    private static Page modulePage(String moduleId, String lead) {
        Module module = ModuleFactory.create(moduleId);
        module.generate(new Random(1), 3);
        Page page = new Page(ModuleFactory.arabicName(moduleId), lead);
        for (String line : ModuleManual.play(moduleId)) {
            page.line(line);
        }
        for (String line : ModuleManual.solution(module, GameOptions.HARD)) {
            page.line(line);
        }
        return page;
    }

    public static int count() {
        return pages().size();
    }
}
