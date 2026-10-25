import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DecisionButtonComponent } from './decision-button.component';
import { DecisionCategory } from '../entities/questionanswer';

const OPTION_ID = 7;
const POSITIVE_CATEGORY = 'Refactoring';
const NEGATIVE_CATEGORY = 'Not a refactoring';

describe('DecisionButtonComponent', () => {
  let component: DecisionButtonComponent;
  let fixture: ComponentFixture<DecisionButtonComponent>;
  let selections: { optionId: number; category: DecisionCategory }[];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DecisionButtonComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DecisionButtonComponent);
    component = fixture.componentInstance;
    selections = [];
    fixture.componentRef.setInput('optionId', OPTION_ID);
    fixture.componentRef.setInput('positiveCategoryName', POSITIVE_CATEGORY);
    fixture.componentRef.setInput('negativeCategoryName', NEGATIVE_CATEGORY);
    component.selectionChanged.subscribe(selection => selections.push(selection));
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('after_initialized_transforms_into_default_state', () => {
    expect(component.selectedDecision).toBeNull();
    expect(button('POSITIVE').textContent).toContain(POSITIVE_CATEGORY);
    expect(button('NEGATIVE').textContent).toContain(NEGATIVE_CATEGORY);
    // undecided - neither category is chosen, and both stay choosable
    expect(button('NEGATIVE').classList.contains('active')).toBe(false);
    expect(button('POSITIVE').classList.contains('active')).toBe(false);
    expect(button('NEGATIVE').disabled).toBe(false);
    expect(button('POSITIVE').disabled).toBe(false);
    expect(selections).toEqual([]);
  });

  it('after_category_selected_transforms_to_selected_state', () => {
    choose('POSITIVE');

    expect(component.selectedDecision).toBe('POSITIVE');
    expect(button('POSITIVE').classList.contains('active')).toBe(true);
    expect(button('NEGATIVE').classList.contains('active')).toBe(false);
    expect(selections).toEqual([{ optionId: OPTION_ID, category: 'POSITIVE' }]);

    // the decision can be revised as long as the question is not evaluated
    choose('NEGATIVE');

    expect(component.selectedDecision).toBe('NEGATIVE');
    expect(button('NEGATIVE').classList.contains('active')).toBe(true);
    expect(button('POSITIVE').classList.contains('active')).toBe(false);
    expect(selections).toEqual([
      { optionId: OPTION_ID, category: 'POSITIVE' },
      { optionId: OPTION_ID, category: 'NEGATIVE' }
    ]);
  });

  it('after_evaluates_transforms_into_locked_state', () => {
    choose('POSITIVE');

    evaluate();

    expect(button('NEGATIVE').disabled).toBe(true);
    expect(button('POSITIVE').disabled).toBe(true);
    // the decision remains visible, it is only frozen
    expect(button('POSITIVE').classList.contains('active')).toBe(true);

    button('NEGATIVE').click();
    fixture.detectChanges();

    expect(component.selectedDecision).toBe('POSITIVE');
    expect(selections).toEqual([{ optionId: OPTION_ID, category: 'POSITIVE' }]);
  });

  function button(category: DecisionCategory): HTMLButtonElement {
    return fixture.nativeElement
      .querySelector(`button[data-testid="${OPTION_ID}"][data-category="${category}"]`) as HTMLButtonElement;
  }

  function choose(category: DecisionCategory): void {
    button(category).click();
    fixture.detectChanges();
  }

  function evaluate(): void {
    fixture.componentRef.setInput('isEvaluated', true);
    fixture.detectChanges();
  }
});
