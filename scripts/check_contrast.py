#!/usr/bin/env python3
"""Finds text and icons that are hard to read on their background, in every app theme.

Run from anywhere: python3 scripts/check_contrast.py [path filter]
Exit code 1 when something is found.

It follows the nesting of composable calls inside one function and compares the color of every
text and icon with the background around it. Limits are WCAG AA: 4.5 for text, 3.0 for icons.
What it cannot know:
- A background set by the caller counts as `surface`. Wrong finding: add the real background to
  CALLER_BACKGROUNDS, or the spot to EXCEPTIONS when it is fine as it is.
- Colors it cannot resolve (parameters, own palettes) are only counted as "unknown".
"""
import collections
import pathlib
import re
import sys

REPO = pathlib.Path(__file__).resolve().parent.parent
SOURCE = REPO / 'composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp'
THEME = SOURCE / 'app/theme'

TEXT_MIN, ICON_MIN = 4.5, 3.0
ROUNDING = 0.05  # 4.46 is shown as 4.5 and counts as 4.5

# Own color palettes, not the app theme
SKIPPED_FOLDERS = ('games/presentation/recap', 'games/presentation/schneaggrodeo', 'app/theme')
UNUSED_SCHEMES = ('phTheme',)

# (file, text color) -> real background, where the caller sets it
CALLER_BACKGROUNDS = {
    # Own chat bubble
    ('chat/presentation/chat/messagecomposables/SmallComposables.kt', 'onPrimaryContainer'): 'primaryContainer',
    ('chat/presentation/chat/messagecomposables/content/poll/PollMessageContentView.kt', 'onPrimaryContainer'): 'primaryContainer',
    # Dev comment
    ('feedback/presentation/uielements/FeedbackDetailDialog.kt', 'onPrimaryContainer'): 'primaryContainer',
    ('chat/presentation/imageviewer/ImageViewerDialog.kt', 'Color.White'): 'Color.Black',
}

# (file, text color, background) -> why it is fine, checked by hand
EXCEPTIONS = {
    ('chatextensions/presentation/split/SplitEntryIcon.kt', 'onSurface', 'secondaryContainer'): 'emoji',
    ('chatextensions/presentation/split/editor/SplitExpenseEditorScreen.kt', 'onSurface', 'secondaryContainer'): 'emoji',
    ('chatextensions/presentation/split/editor/SplitExpenseEditorScreen.kt', 'onBackground', 'primaryContainer'): 'emoji',
    ('sharedUi/buttons/NormalButton.kt', 'onSurfaceVariant', 'onBackground'): 'a disabled button has its own colors',
    ('games/presentation/schneaggahus/SchneaggaHusScreen.kt', 'error@0.3', 'surface'): 'spent lives, faint on purpose',
    ('events/presentation/uielements/calendar/EventsMonthView.kt', 'onSurfaceVariant@0.4', 'surface'): 'days of other months, faint on purpose (user, 2026-12-12)',
    ('sharedUi/popups/ChangelogPopup.kt', 'onPrimaryContainer@0.5', 'primaryContainer'): 'decoration (user, 2026-12-12)',
    # Accents on cards, a bit weak in Anna, Terracotta dark and Curator (3.3 to 4.4): accepted (user, 2026-12-12)
    ('games/presentation/GameOverOverlay.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/dartcounter/DartCounter.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/dartcounter/DartCounter.kt', 'error', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/fourinarow/FourInARowSetupContent.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/fourinarow/FourInARowSetupContent.kt', 'error', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/honeycomb/HoneycombScreen.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/morse/MorseScreen.kt', 'error', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/tictactoe/TicTacToeScreen.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
    ('games/presentation/tictactoe/TicTacToeScreen.kt', 'error', 'surfaceContainerHighest'): 'accent on a card',
    ('tags/presentation/aboutme/AboutMeFixedGroups.kt', 'primary', 'surfaceContainerHighest'): 'accent on a card',
}

TEXTS = {'Text', 'ComboText', 'AutoScrollText'}
ICONS = {'Icon'}

# Composable -> (argument with its background, default background); 'colors' = xyzColors(containerColor = ...)
CONTAINERS = {
    'Surface': ('color', 'surface'),
    'Card': ('colors', 'surfaceContainerHighest'),
    'ElevatedCard': ('colors', 'surfaceContainerLow'),
    'OutlinedCard': ('colors', 'surface'),
    'Button': ('colors', 'primary'),
    'FilledTonalButton': ('colors', 'secondaryContainer'),
    'FloatingActionButton': ('containerColor', 'primaryContainer'),
    'SmallFloatingActionButton': ('containerColor', 'primaryContainer'),
    'ExtendedFloatingActionButton': ('containerColor', 'primaryContainer'),
    'AlertDialog': ('containerColor', 'surfaceContainerHigh'),
    'ModalBottomSheet': ('containerColor', 'surfaceContainerLow'),
    'DropdownMenu': ('containerColor', 'surfaceContainer'),
    'Scaffold': ('containerColor', 'background'),
    'Badge': ('containerColor', 'error'),
}
# Composables without a background of their own -> default content color, None = inherited
TRANSPARENT = {'OutlinedButton': 'primary', 'TextButton': 'primary', 'IconButton': None, 'FilledIconButton': None}


# ---------------------------------------------------------------- colors (r, g, b, alpha)

def to_linear(c):
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def to_srgb(c):
    c = min(1.0, max(0.0, c))
    return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055


def over(front, back):
    return tuple(front[3] * f + (1 - front[3]) * b for f, b in zip(front[:3], back[:3])) + (1.0,)


def contrast(a, b):
    low, high = sorted(sum(w * to_linear(c) for w, c in zip((0.2126, 0.7152, 0.0722), x)) for x in (a, b))
    return (high + 0.05) / (low + 0.05)


def mix(a, b, part):
    """Like Compose's Color lerp, which mixes in Oklab."""
    def to_oklab(color):
        r, g, b_ = map(to_linear, color[:3])
        l, m, s = (v ** (1 / 3) for v in (
            0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b_,
            0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b_,
            0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b_))
        return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)

    if part == 0:
        return a
    x, y, z = (p + (q - p) * part for p, q in zip(to_oklab(a), to_oklab(b)))
    l, m, s = (v ** 3 for v in (x + 0.3963377774 * y + 0.2158037573 * z,
                                x - 0.1055613458 * y - 0.0638541728 * z,
                                x - 0.0894841775 * y - 1.2914855480 * z))
    return (to_srgb(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s),
            to_srgb(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s),
            to_srgb(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s), 1.0)


# ---------------------------------------------------------------- themes

def readable_on(color, background, text):
    """Same as Color.readableOn in ReadableColor.kt."""
    mixed = (mix(color, text, step / 10) for step in range(11))
    return next((c for c in mixed if contrast(c, background) >= TEXT_MIN), text)


def with_readable_accents(scheme):
    """Same as ColorScheme.withReadableAccents in ReadableColorScheme.kt."""
    result = dict(scheme)
    for accent, content in (('primary', 'onPrimary'), ('secondary', 'onSecondary'),
                            ('tertiary', 'onTertiary'), ('error', 'onError')):
        color = scheme[accent]
        for background in ('surface', 'surfaceContainerHigh'):
            color = readable_on(color, scheme[background], scheme['onSurface'])
        strongest = max((scheme['surface'], scheme['onSurface']), key=lambda c: contrast(c, color))
        result[accent], result[content] = color, readable_on(scheme[content], color, strongest)
    return result


def load_themes():
    values = {m[1]: m[2].strip() for m in re.finditer(
        r'val (\w+)(?:\s*:\s*Color)?\s*=\s*([^/\n]+)', (THEME / 'Color.kt').read_text())}

    def parse(expression):
        expression = expression.strip()
        if m := re.match(r'(.+)\.copy\(alpha\s*=\s*([\d.]+)f\)$', expression):
            return parse(m[1])[:3] + (float(m[2]),)
        if m := re.match(r'Color\(0x(\w{2})(\w{2})(\w{2})(\w{2})\)', expression):
            alpha, r, g, b = (int(v, 16) / 255 for v in m.groups())
            return r, g, b, alpha
        if expression in BLACK_WHITE:
            return BLACK_WHITE[expression]
        if expression in values:
            return parse(values[expression])
        sys.exit(f'Theme color not understood: {expression}')

    themes = {}
    source = (THEME / 'SchneaggchatTheme.kt').read_text()
    for m in re.finditer(r'val (\w+) = (?:light|dark)ColorScheme\((.*?)\n\)', source, re.S):
        if m[1] in UNUSED_SCHEMES:
            continue
        roles = re.finditer(r'^\s*(\w+) = ([^/\n]+?),?\s*(?://.*)?$', m[2], re.M)
        themes[m[1].replace('Scheme', '')] = with_readable_accents({r[1]: parse(r[2]) for r in roles})
    return themes


BLACK_WHITE = {'Color.White': (1.0, 1.0, 1.0, 1.0), 'Color.Black': (0.0, 0.0, 0.0, 1.0)}
THEMES = load_themes()
ROLES = set.intersection(*(set(scheme) for scheme in THEMES.values()))


def content_role(background):
    """Same idea as Material's contentColorFor."""
    role = 'on' + background[0].upper() + background[1:]
    return role if role in ROLES else 'onSurface'


# ---------------------------------------------------------------- Kotlin source

def without_comments_and_strings(source):
    """Blanks them out, positions and line numbers stay the same."""
    return re.sub(r'//[^\n]*|/\*.*?\*/|""".*?"""|"(?:\\.|[^"\\\n])*"',
                  lambda m: re.sub(r'[^\n]', ' ', m[0]), source, flags=re.S)


def closing(source, start):
    opening = source[start]
    end = {'(': ')', '{': '}'}[opening]
    depth = 0
    for i in range(start, len(source)):
        depth += (source[i] == opening) - (source[i] == end)
        if depth == 0:
            return i
    return len(source) - 1


def arguments(source):
    """(named arguments, positional arguments) of the text between two parentheses."""
    parts, depth, start = [], 0, 0
    for i, char in enumerate(source):
        depth += (char in '({[') - (char in ')}]')
        if char == ',' and depth == 0:
            parts.append(source[start:i])
            start = i + 1
    parts.append(source[start:])
    named, positional = {}, []
    for part in parts:
        if m := re.match(r'\s*(\w+)\s*=(?!=)\s*(.*)', part, re.S):
            named[m[1]] = m[2].strip()
        elif part.strip():
            positional.append(part.strip())
    return named, positional


# ---------------------------------------------------------------- color expressions

# One possible color: the conditions it needs {(condition, True/False)}, color role, alpha
Option = collections.namedtuple('Option', 'conditions role alpha')


def always(role):
    return [Option(frozenset(), role, 1.0)]


def when(options, condition, value):
    while condition.startswith('!') and re.match(r'!+\w+$', condition):
        condition, value = condition[1:], not value
    return [o._replace(conditions=o.conditions | {(condition, value)}) for o in options]


def compatible(a, b):
    return not any((condition, not value) in b.conditions for condition, value in a.conditions)


def squeeze(condition):
    return re.sub(r'\s+', '', condition)


def unwrap(block):
    block = block.strip()
    return block[1:closing(block, 0)] if block.startswith('{') else block


COLOR = re.compile(r'(?:(?:MaterialTheme\.colorScheme|colorScheme|colors|scheme)\.(\w+)|(Color\.(?:White|Black)))'
                   r'(?:\.copy\(\s*alpha\s*=\s*([\d.]+)f\s*\))?$')


def resolve(expression, source, position, depth=0):
    """Every color the expression can have, empty when it is not understood."""
    expression = (expression or '').strip()
    if not expression or depth > 6:
        return []

    def inner(text, at=position):
        return resolve(text, source, at, depth + 1)

    if m := re.match(r'if\s*\(', expression):
        end = closing(expression, m.end() - 1)
        condition, rest = squeeze(expression[m.end():end]), expression[end + 1:].strip()
        split = closing(rest, 0) + 1 if rest.startswith('{') else (re.search(r'\belse\b', rest) or re.search('$', rest)).start()
        other = re.sub(r'^\s*else\b', '', rest[split:])
        return when(inner(unwrap(rest[:split])), condition, True) + when(inner(unwrap(other)), condition, False)

    if m := re.match(r'when\s*\{', expression):
        options, failed = [], []
        for branch in re.split(r'\n', unwrap(expression[m.end() - 1:])):
            if '->' not in branch:
                continue
            condition, value = (part.strip() for part in branch.split('->', 1))
            found = inner(value)
            for earlier in failed:
                found = when(found, earlier, False)
            options += found if condition == 'else' else when(found, squeeze(condition), True)
            failed.append(squeeze(condition))
        return options

    if m := COLOR.match(expression):
        role = m[1] or m[2]
        return [Option(frozenset(), role, float(m[3] or 1))] if role in ROLES or role in BLACK_WHITE else []

    if m := re.match(r'contentColorFor\((.*)\)$', expression, re.S):
        return [o._replace(role=content_role(o.role), alpha=1.0) for o in inner(m[1])]

    if re.match(r'\w+$', expression):
        definitions = list(re.finditer(rf'\bval {expression}(?:\s*:\s*\w+)?\s*=\s*', source[:position]))
        if definitions:
            start = definitions[-1].end()
            return inner(source[start:end_of_statement(source, start)], start)
    return []


def end_of_statement(source, start):
    depth = 0
    for i in range(start, len(source)):
        depth += (source[i] in '({') - (source[i] in ')}')
        if depth < 0:
            return i
        if source[i] == '\n' and depth == 0 and source[start:i].strip() and not re.match(r'\s*(else\b|\.)', source[i + 1:]):
            return i
    return len(source)


# ---------------------------------------------------------------- walking the composables

Finding = collections.namedtuple('Finding', 'file line element text background themes')


class FileCheck:
    def __init__(self, path):
        self.file = path.relative_to(SOURCE).as_posix()
        self.source = without_comments_and_strings(path.read_text())
        self.findings, self.checked, self.unknown = [], 0, 0

    def run(self):
        for m in re.finditer(r'\bfun\s+(?:<[^>]*>\s*)?(?:\w+\.)*\w+\s*\(', self.source):
            annotations = self.source[max(0, self.source.rfind('\n\n', 0, m.start())):m.start()]
            end = closing(self.source, m.end() - 1)
            body = re.match(r'[^{=\n]*\{', self.source[end + 1:])
            if '@Composable' in annotations and body:
                start = end + body.end()
                self.walk(start + 1, closing(self.source, start), always('surface'), always('onSurface'))
        return self

    def walk(self, start, end, background, content):
        """background and content (inherited text color) are lists of options, empty = unknown."""
        call = re.compile(r'(?<!\.)\b([A-Z]\w*)\s*([({])')
        while m := call.search(self.source, start, end):
            name, opening = m[1], m.end() - 1
            close = closing(self.source, opening)
            named, positional = {}, []
            if m[2] == '(':
                named, positional = arguments(self.source[opening + 1:close])
                if lambda_start := re.match(r'\s*\{', self.source[close + 1:]):
                    close = closing(self.source, close + lambda_start.end())
            inner_background = self.modifier_background(named, positional, background, m.start())
            inner_background, inner_content = self.container(
                name, named, positional, inner_background, content, m.start())
            if name in TEXTS or name in ICONS:
                self.check(name, named, inner_background, inner_content, m.start())
            self.walk(opening + 1, close, inner_background, inner_content)
            start = close + 1

    def modifier_background(self, named, positional, background, position):
        modifier = named.get('modifier') or next((p for p in positional if 'odifier' in p), '')
        for m in re.finditer(r'\.background\(', modifier):
            color_named, color_positional = arguments(modifier[m.end():closing(modifier, m.end() - 1)])
            color = color_named.get('color') or next(iter(color_positional), None)
            options = resolve(color, self.source, position)
            # `if (x) Modifier.background(...) else Modifier`: without x the outer background stays
            conditions = list(re.finditer(r'\bif\s*\(', modifier[:m.start()]))
            if options and conditions:
                end = closing(modifier, conditions[-1].end() - 1)
                if re.match(r'\s*\{?\s*(Modifier|it)\s*$', modifier[end + 1:m.start()]):
                    condition = squeeze(modifier[conditions[-1].end():end])
                    options = when(options, condition, True) + when(background, condition, False)
            background = options
        return background

    def container(self, name, named, positional, background, content, position):
        if name == 'CompositionLocalProvider':
            provided = next((p for p in positional if 'LocalContentColor' in p), None)
            return background, self.content(provided.split('provides')[1], content, position) if provided else content
        if name not in CONTAINERS and name not in TRANSPARENT:
            return background, content

        argument, default = CONTAINERS.get(name, ('colors', None))
        own_colors = self.button_or_card_colors(named.get('colors'), content, position)
        color = named.get(argument) if argument != 'colors' else None
        if color:
            background = resolve(color, self.source, position)
        elif argument == 'colors' and 'colors' in named and own_colors is None:
            return [], []
        elif own_colors and own_colors['containerColor']:
            background = [o if o.role else o._replace(role=default) for o in own_colors['containerColor'] if o.role or default] or background
        elif default:
            background = always(default)

        if 'contentColor' in named:
            content = self.content(named['contentColor'], content, position)
        elif own_colors and any(o.role for o in own_colors['contentColor']):
            content = own_colors['contentColor']
        elif name in CONTAINERS:
            content = [o._replace(role=content_role(o.role), alpha=1.0) for o in background]
        elif TRANSPARENT[name]:
            content = always(TRANSPARENT[name])
        return background, content

    def button_or_card_colors(self, expression, inherited, position):
        """containerColor and contentColor of `cardColors(...)`, also of `if (x) cardColors(...) else cardColors()`.

        Role None = default color. Returns None when the expression is something else."""
        if not expression:
            return None
        calls = list(re.finditer(r'\w*[cC]olors\(', expression))
        if not calls:
            return None
        condition = re.match(r'if\s*\(', expression)
        condition = condition and squeeze(expression[condition.end():closing(expression, condition.end() - 1)])
        result = {'containerColor': [], 'contentColor': []}
        for index, call in enumerate(calls[:2] if condition else calls[:1]):
            named, _ = arguments(expression[call.end():closing(expression, call.end() - 1)])
            for key, options in result.items():
                found = self.content(named[key], inherited, position) if key in named else always(None)
                options += when(found, condition, index == 0) if condition else found
        return result

    def content(self, expression, inherited, position):
        """Like resolve, but also understands LocalContentColor.current."""
        if m := re.match(r'\s*LocalContentColor\.current(?:\.copy\(\s*alpha\s*=\s*([\d.]+)f\s*\))?\s*$', expression):
            return [o._replace(alpha=o.alpha * float(m[1] or 1)) for o in inherited]
        return resolve(expression, self.source, position)

    def check(self, element, named, background, content, position):
        color = named.get('color') or named.get('tint')
        if not color and (m := re.search(r'\bcolor\s*=\s*([^,)]+)', named.get('style', ''))):
            color = m[1]
        if color and color != 'Color.Unspecified':
            content = self.content(color, content, position)
        if not background or not content:
            self.unknown += 1
            return
        self.checked += 1
        line = self.source.count('\n', 0, position) + 1
        limit = ICON_MIN if element in ICONS else TEXT_MIN
        pairs = {}
        for text in content:
            for back in background:
                if compatible(back, text):
                    if label(back) == 'surface':
                        back = back._replace(role=CALLER_BACKGROUNDS.get((self.file, text.role), 'surface'))
                    pairs[label(text), label(back)] = text, back
        for (text_label, back_label), (text, back) in pairs.items():
            if (self.file, text_label, back_label) in EXCEPTIONS:
                continue
            ratios = {theme: ratio(scheme, text, back) for theme, scheme in THEMES.items()}
            weak = {theme: value for theme, value in ratios.items() if value < limit - ROUNDING}
            if weak:
                self.findings.append(Finding(self.file, line, element, text_label, back_label, weak))


def label(option):
    return option.role if option.alpha == 1 else f'{option.role}@{option.alpha:g}'


def ratio(scheme, text, background):
    def shown(option, behind):
        r, g, b, alpha = BLACK_WHITE.get(option.role) or scheme[option.role]
        return over((r, g, b, alpha * option.alpha), behind)

    shown_background = shown(background, scheme['surface'])
    return contrast(shown(text, shown_background), shown_background)


def main():
    path_filter = sys.argv[1] if len(sys.argv) > 1 else ''
    files = [p for p in sorted(SOURCE.rglob('*.kt'))
             if not p.relative_to(SOURCE).as_posix().startswith(SKIPPED_FOLDERS) and path_filter in p.as_posix()]
    checks = [FileCheck(path).run() for path in files]
    findings = [finding for check in checks for finding in check.findings]
    for f in findings:
        themes = ', '.join(f'{theme} {value:.1f}' for theme, value in sorted(f.themes.items(), key=lambda t: t[1]))
        print(f'{f.file}:{f.line} {f.element}: {f.text} on {f.background} ({themes})')
    print(f'\n{len(findings)} findings, {sum(c.checked for c in checks)} texts and icons checked in '
          f'{len(THEMES)} themes, {sum(c.unknown for c in checks)} unknown')
    sys.exit(1 if findings else 0)


if __name__ == '__main__':
    main()
