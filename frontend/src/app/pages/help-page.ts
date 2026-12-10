import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

const SECTIONS = [
  { id: 'notacion', title: 'Cómo se escriben los enunciados' },
  { id: 'enunciados', title: 'Leer un enunciado' },
  { id: 'tablas', title: 'Tablas de verdad' },
  { id: 'formas-normales', title: 'Formas normales' },
  { id: 'resolucion', title: 'Resolución' },
  { id: 'deduccion', title: 'Deducción natural' },
  { id: 'pistas', title: 'Pistas' },
  { id: 'limites', title: 'Límites y aviso' },
];

const PRECEDENCE = [
  { input: 'P ∧ Q ∨ R', reading: '(P ∧ Q) ∨ R' },
  { input: 'P ∨ Q ∧ R', reading: '(P ∨ Q) ∧ R' },
  { input: 'P → Q → R', reading: '(P → Q) → R' },
  { input: '¬P ∧ Q', reading: '(¬P) ∧ Q' },
  { input: 'P ∧ Q → R ∨ S', reading: '(P ∧ Q) → (R ∨ S)' },
];

const CONNECTIVES = [
  { formula: 'A ∧ B', value: 'V solo si A y B son V' },
  { formula: 'A ∨ B', value: 'V si al menos uno es V' },
  { formula: 'A → B', value: 'F solo si A es V y B es F' },
  { formula: '¬A', value: 'V si A es F, y al revés' },
];

const LAWS = [
  { law: '1. Idempotencia', a: 'A ∧ A = A', b: 'A ∨ A = A' },
  { law: '2. Conmutatividad', a: 'A ∧ B = B ∧ A', b: 'A ∨ B = B ∨ A' },
  { law: '3. Asociatividad', a: 'A ∧ (B ∧ C) = (A ∧ B) ∧ C', b: 'A ∨ (B ∨ C) = (A ∨ B) ∨ C' },
  { law: '4. Absorción', a: 'A ∧ (B ∨ A) = A', b: 'A ∨ (B ∧ A) = A' },
  {
    law: '5. Distributividad',
    a: 'A ∧ (B ∨ C) = (A ∧ B) ∨ (A ∧ C)',
    b: 'A ∨ (B ∧ C) = (A ∨ B) ∧ (A ∨ C)',
  },
  { law: '6. Ínfimo', a: 'A ∧ □ = □', b: 'A ∨ □ = A' },
  { law: '7. Supremo', a: 'A ∧ ■ = A', b: 'A ∨ ■ = ■' },
  { law: '8. Complementariedad', a: 'A ∧ ¬A = □', b: 'A ∨ ¬A = ■' },
  { law: 'De Morgan', a: '¬(A ∧ B) = ¬A ∨ ¬B', b: '¬(A ∨ B) = ¬A ∧ ¬B' },
  { law: 'Involución', a: '¬¬A = A', b: '' },
  { law: 'Implicación', a: 'A → B = ¬A ∨ B', b: '' },
];

const BASIC_RULES = [
  {
    name: 'Introducción de la conjunción',
    abbr: 'I∧',
    needs: 'A y B',
    gives: 'A ∧ B',
    refs: '2 líneas',
  },
  {
    name: 'Eliminación de la conjunción',
    abbr: 'E∧',
    needs: 'A ∧ B',
    gives: 'A o B',
    refs: '1 línea',
  },
  {
    name: 'Introducción de la disyunción',
    abbr: 'I∨',
    needs: 'A',
    gives: 'A ∨ B o B ∨ A (B cualquiera)',
    refs: '1 línea',
  },
  {
    name: 'Eliminación de la disyunción (prueba por casos)',
    abbr: 'E∨',
    needs: 'A ∨ B; una subdeducción de A que acaba en C y otra de B que acaba en C',
    gives: 'C, fuera de las dos',
    refs: 'la disyunción y el final de cada subdeducción',
  },
  {
    name: 'Introducción de la implicación',
    abbr: 'I→',
    needs: 'una subdeducción con hipótesis A que llega a B',
    gives: 'A → B, fuera de la subdeducción',
    refs: 'la hipótesis y la línea de B',
  },
  {
    name: 'Eliminación de la implicación (modus ponens)',
    abbr: 'E→',
    needs: 'A → B y A',
    gives: 'B',
    refs: '2 líneas, en cualquier orden',
  },
  {
    name: 'Introducción de la negación (reducción al absurdo)',
    abbr: 'I¬',
    needs: 'una subdeducción con hipótesis A que contiene B y ¬B',
    gives: '¬A, fuera de la subdeducción',
    refs: 'la hipótesis, B y ¬B',
  },
  { name: 'Eliminación de la negación', abbr: 'E¬', needs: '¬¬A', gives: 'A', refs: '1 línea' },
  {
    name: 'Iteración',
    abbr: 'it',
    needs: 'A en el mismo ámbito o en uno exterior',
    gives: 'A',
    refs: '1 línea',
  },
];

const DERIVED_RULES = [
  { name: 'Silogismo hipotético', abbr: 'SH', scheme: 'A → B, B → C ⊢ A → C' },
  { name: 'Quodlibet sequitur', abbr: 'QS', scheme: 'A, ¬A ⊢ B' },
  { name: 'Silogismo disyuntivo', abbr: 'SD', scheme: 'A ∨ B, ¬A ⊢ B' },
  { name: 'Modus tollens', abbr: 'MT', scheme: 'A → B, ¬B ⊢ ¬A' },
  { name: 'Resolución', abbr: 'Res', scheme: 'A ∨ B, ¬A ∨ C ⊢ B ∨ C' },
];

const EQUIVALENCES = [
  '¬¬A ⊣⊢ A',
  'A → B ⊣⊢ ¬B → ¬A (contrarrecíproco)',
  'A → B ⊣⊢ ¬A ∨ B',
  '¬(A → B) ⊣⊢ A ∧ ¬B',
  '¬(A ∨ B) ⊣⊢ ¬A ∧ ¬B (De Morgan)',
  '¬(A ∧ B) ⊣⊢ ¬A ∨ ¬B (De Morgan)',
  'A ∧ B → C ⊣⊢ A → (B → C)',
];

@Component({
  selector: 'app-help-page',
  imports: [RouterLink],
  template: `
    <h1>Cómo funciona</h1>
    <p class="intro">
      Esta herramienta sirve para practicar la lógica de enunciados del módulo de la UOC. No es una
      IA: un motor de cálculo resuelve o comprueba cada ejercicio con las mismas reglas y la misma
      notación que los apuntes, y enseña cada paso. Si algo de aquí no coincide con los apuntes,
      mandan los apuntes.
    </p>

    <nav class="toc" aria-label="Índice">
      <ol>
        @for (s of sections; track s.id) {
          <li>
            <a routerLink="/como-funciona" [fragment]="s.id">{{ s.title }}</a>
          </li>
        }
      </ol>
    </nav>

    <section id="notacion">
      <h2>Cómo se escriben los enunciados</h2>
      <p>
        Los <strong>átomos</strong> son letras mayúsculas (P, Q, K…). Las conectivas son
        <strong>¬</strong> (negación), <strong>∧</strong> (conjunción),
        <strong>∨</strong> (disyunción) y <strong>→</strong> (implicación). No hay ↔ ni disyunción
        exclusiva: A ↔ B se escribe (A → B) ∧ (B → A).
      </p>
      <p>
        Puedes usar los botones o el teclado: <kbd>~</kbd> o <kbd>!</kbd> para ¬,
        <kbd>&amp;</kbd> para ∧, <kbd>|</kbd> para ∨, <kbd>-&gt;</kbd> para → y <kbd>:.</kbd> para
        ∴. La <kbd>v</kbd> minúscula no es ∨.
      </p>
      <h3>La precedencia de la UOC (¡no es la habitual!)</h3>
      <ol>
        <li>Primero <strong>¬</strong>.</li>
        <li>
          Después <strong>∧ y ∨, con la misma prioridad</strong>, de izquierda a derecha. No es
          verdad que ∧ vaya antes que ∨.
        </li>
        <li>Por último <strong>→</strong>, también de izquierda a derecha.</li>
      </ol>
      <table>
        <caption>
          Cómo se lee cada expresión
        </caption>
        <thead>
          <tr>
            <th scope="col">Escribes</th>
            <th scope="col">Se lee</th>
          </tr>
        </thead>
        <tbody>
          @for (p of precedence; track p.input) {
            <tr>
              <td>{{ p.input }}</td>
              <td>{{ p.reading }}</td>
            </tr>
          }
        </tbody>
      </table>
      <p>
        Un <strong>razonamiento</strong> son premisas separadas por comas y la conclusión después de
        ∴: <code>P → Q, ¬Q ∴ ¬P</code>. Sin premisas (<code>∴ P → P</code>) se pregunta si la
        conclusión es un teorema.
      </p>
    </section>

    <section id="enunciados">
      <h2>Leer un enunciado</h2>
      <p>
        En <a routerLink="/enunciados">Enunciados</a> escribes y se comprueba mientras escribes. Te
        dice si está bien formado (y, si no, en qué columna está el error), cómo se lee con todos
        los paréntesis, cuál es su conectiva principal, en qué orden se agrupa y qué paréntesis
        sobran. Es lo que piden los ejercicios 1 a 3.
      </p>
    </section>

    <section id="tablas">
      <h2>Tablas de verdad</h2>
      <table>
        <caption>
          El valor de cada conectiva
        </caption>
        <tbody>
          @for (c of connectives; track c.formula) {
            <tr>
              <td>{{ c.formula }}</td>
              <td>{{ c.value }}</td>
            </tr>
          }
        </tbody>
      </table>
      <ul>
        <li>
          La tabla usa V y F, pone los átomos en el orden en que aparecen, empieza con todo V y el
          primer átomo es el que cambia más despacio.
        </li>
        <li>
          Un enunciado es una <strong>tautología</strong> si es V en todas las filas (es un
          teorema), una <strong>antinomia</strong> si es F en todas (una contradicción) y
          <strong>contingente</strong> si depende de la fila.
        </li>
        <li>
          Un razonamiento es <strong>válido</strong> si en todas las filas en que las premisas son V
          la conclusión también lo es. Una fila con las premisas V y la conclusión F es un
          <strong>contraejemplo</strong>.
        </li>
        <li>
          Si ninguna fila hace V todas las premisas, son <strong>inconsistentes</strong> y el
          razonamiento es válido sea cual sea la conclusión.
        </li>
        <li>
          Dos enunciados son <strong>equivalentes</strong> si tienen la misma tabla. Si no lo son,
          se muestra la fila que los distingue.
        </li>
      </ul>
    </section>

    <section id="formas-normales">
      <h2>Formas normales</h2>
      <p>
        La <strong>FNC</strong> es una conjunción de disyunciones de literales (un literal es un
        átomo o un átomo negado); la <strong>FND</strong>, una disyunción de conjunciones. El método
        tiene 5 pasos: eliminar →, interiorizar ¬ con De Morgan, quitar dobles negaciones,
        distribuir (5b para la FNC, 5a para la FND) y simplificar. Cada cambio cita su ley. ■ es el
        teorema (supremo) y □ la contradicción (ínfimo).
      </p>
      <table class="laws">
        <caption>
          Las leyes
        </caption>
        <thead>
          <tr>
            <th scope="col">Ley</th>
            <th scope="col">a</th>
            <th scope="col">b</th>
          </tr>
        </thead>
        <tbody>
          @for (l of laws; track l.law) {
            <tr>
              <td>{{ l.law }}</td>
              <td>{{ l.a }}</td>
              <td>{{ l.b }}</td>
            </tr>
          }
        </tbody>
      </table>
    </section>

    <section id="resolucion">
      <h2>Resolución</h2>
      <ol>
        <li>Se toman las premisas y la negación de la conclusión.</li>
        <li>Se pasan a FNC y se separan en cláusulas: es el conjunto S.</li>
        <li>
          Se resuelven pares de cláusulas: de A ∨ B y ¬A ∨ C sale B ∨ C. Cada paso elimina un solo
          par complementario.
        </li>
        <li>Si se llega a la cláusula vacía □, el razonamiento es válido. Si no, no lo es.</li>
      </ol>
      <p>Hay tres estrategias:</p>
      <ul>
        <li><strong>General:</strong> cualquier par de cláusulas.</li>
        <li>
          <strong>Lineal:</strong> cada resolvente (la troncal) se resuelve con una cláusula de S o
          con una troncal anterior (la lateral), eliminando siempre el literal de más a la derecha.
          Si se atasca, se replantea la última decisión que tenía alternativas.
        </li>
        <li>
          <strong>Conjunto de apoyo:</strong> la lineal, empezando por las cláusulas de la negación
          de la conclusión.
        </li>
      </ul>
      <p>
        Antes se puede <strong>simplificar</strong>: se quitan las cláusulas con un literal puro
        (cuyo contrario no aparece) y las subsumidas (las que contienen todos los literales de
        otra).
      </p>
      <p>
        También puedes escribir tu resolución y comprobarla: una línea por cláusula, con
        <code>S</code> o <code>R i, j</code>.
      </p>
    </section>

    <section id="deduccion">
      <h2>Deducción natural</h2>
      <p>
        Una demostración es una lista de líneas: número, enunciado y la regla con las líneas que
        usa. <code>P</code> es una premisa y <code>H</code> una hipótesis, que abre una subdeducción
        (un nivel más de sangría). Las subdeducciones solo se cierran con I→, I¬ o E∨. Ejemplo:
      </p>
      <pre class="example">
1  P → Q      P
2  ¬Q         P
3  | P        H
4  | Q        E→ 3, 1
5  | ¬Q       it 2
6  ¬P         I¬ 3, 4, 5</pre>
      <h3>Las 9 reglas básicas</h3>
      <div class="table-wrap">
        <table class="basic-rules">
          <thead>
            <tr>
              <th scope="col">Regla</th>
              <th scope="col">Abrev.</th>
              <th scope="col">Necesita</th>
              <th scope="col">Da</th>
              <th scope="col">Líneas que cita</th>
            </tr>
          </thead>
          <tbody>
            @for (r of basicRules; track r.abbr) {
              <tr>
                <td>{{ r.name }}</td>
                <td>{{ r.abbr }}</td>
                <td>{{ r.needs }}</td>
                <td>{{ r.gives }}</td>
                <td>{{ r.refs }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
      <h3>Lo que se comprueba en cada línea</h3>
      <ul>
        <li>Se cita la línea entera: de R ∨ Q no se puede sacar Q para usarlo en I∧.</li>
        <li>
          Se respeta la precedencia: R ∧ T → P es una implicación, así que E∧ no se le aplica.
        </li>
        <li>
          Solo se citan líneas del mismo ámbito o de uno que lo contiene, nunca de una subdeducción
          ya cerrada; la iteración no saca nada hacia fuera.
        </li>
        <li>En E∨ las dos subdeducciones son independientes.</li>
        <li>
          La demostración está acabada cuando la conclusión aparece fuera de toda subdeducción.
        </li>
      </ul>
      <h3>Con «Todas las reglas»</h3>
      <table class="derived-rules">
        <caption>
          Reglas derivadas
        </caption>
        <thead>
          <tr>
            <th scope="col">Regla</th>
            <th scope="col">Abrev.</th>
            <th scope="col">Esquema</th>
          </tr>
        </thead>
        <tbody>
          @for (r of derivedRules; track r.abbr) {
            <tr>
              <td>{{ r.name }}</td>
              <td>{{ r.abbr }}</td>
              <td>{{ r.scheme }}</td>
            </tr>
          }
        </tbody>
      </table>
      <p>
        <strong>Equivalencias deductivas</strong> (<code>ED</code>, citando una línea). Se pueden
        aplicar a cualquier parte del enunciado:
      </p>
      <ol class="equivalences">
        @for (e of equivalences; track e) {
          <li>{{ e }}</li>
        }
      </ol>
      <p>
        <strong>Teoremas</strong> (<code>TE</code>, sin citar líneas): cualquier tautología, como A
        → A, ¬(A ∧ ¬A) o A ∨ ¬A.
      </p>
    </section>

    <section id="pistas">
      <h2>Pistas</h2>
      <p>
        En formas normales, resolución y deducción natural puedes pedir una pista de tres niveles:
      </p>
      <ol>
        <li><strong>Enfoque:</strong> qué estrategia seguir ahora.</li>
        <li><strong>Regla:</strong> qué regla o ley aplicar.</li>
        <li><strong>Líneas:</strong> la línea concreta, que puedes añadir con un clic.</li>
      </ol>
      <p>
        Las pistas parten de lo que ya has escrito, y antes de enseñarlas el motor comprueba que son
        correctas.
      </p>
    </section>

    <section id="limites">
      <h2>Límites y aviso</h2>
      <ul>
        <li>
          Hasta 10 átomos (1024 filas) y 2000 caracteres por entrada. Un cálculo que tarda más de 5
          segundos se corta.
        </li>
        <li>
          El servidor gratuito se duerme si nadie lo usa: la primera petición puede tardar hasta un
          minuto.
        </li>
        <li>
          Es una herramienta de práctica no oficial: no sustituye a los apuntes ni al profesorado.
          No guarda lo que escribes.
        </li>
      </ul>
    </section>
  `,
})
export class HelpPage {
  protected readonly sections = SECTIONS;
  protected readonly precedence = PRECEDENCE;
  protected readonly connectives = CONNECTIVES;
  protected readonly laws = LAWS;
  protected readonly basicRules = BASIC_RULES;
  protected readonly derivedRules = DERIVED_RULES;
  protected readonly equivalences = EQUIVALENCES;
}
