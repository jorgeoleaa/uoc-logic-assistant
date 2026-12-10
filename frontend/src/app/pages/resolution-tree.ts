import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { DerivationLine } from '../api/api.models';

interface Node {
  line: DerivationLine;
  trunk?: Node;
  lateral?: Node;
}

/** The inverted tree of a refutation: □ at the bottom, the parents of each resolvent above it. */
@Component({
  selector: 'app-resolution-tree',
  template: `
    @if (root(); as r) {
      <div class="tree" role="tree" aria-label="Árbol de resolución">
        <ng-container *ngTemplateOutlet="node; context: { $implicit: r, role: 'root' }" />
      </div>
    }
    <ng-template #node let-n let-role="role">
      <div class="node" role="treeitem" [attr.aria-label]="label(n, role)">
        @if (n.trunk) {
          <div class="parents" role="group">
            <ng-container
              *ngTemplateOutlet="node; context: { $implicit: n.trunk, role: 'trunk' }"
            />
            <ng-container
              *ngTemplateOutlet="node; context: { $implicit: n.lateral, role: 'lateral' }"
            />
          </div>
        }
        <span
          class="clause"
          [class.trunk]="linear() && role !== 'lateral' && n.trunk"
          [class.lateral]="linear() && role === 'lateral'"
          [class.empty]="n.line.clause === '□'"
        >
          <small>{{ n.line.number }}</small> {{ n.line.clause }}
        </span>
      </div>
    </ng-template>
  `,
  imports: [NgTemplateOutlet],
})
export class ResolutionTree {
  readonly derivation = input.required<readonly DerivationLine[]>();
  readonly linear = input(false);

  protected readonly root = computed<Node | null>(() => {
    const lines = this.derivation();
    const last = lines.at(-1);
    if (!last || last.clause !== '□') return null;
    const byNumber = new Map(lines.map((l) => [l.number, l]));
    const build = (l: DerivationLine): Node => ({
      line: l,
      trunk: l.trunk ? build(byNumber.get(l.trunk)!) : undefined,
      lateral: l.lateral ? build(byNumber.get(l.lateral)!) : undefined,
    });
    return build(last);
  });

  protected label(n: Node, role: string): string {
    const kind = role === 'lateral' ? 'lateral' : role === 'trunk' ? 'troncal' : 'resultado';
    return `Línea ${n.line.number}, ${n.line.clause}, ${kind}`;
  }
}
