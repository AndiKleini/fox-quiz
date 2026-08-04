import { Component, computed, effect, inject, input, OnInit, output, WritableSignal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import {
  FormGroup,
  ReactiveFormsModule,
  FormBuilder,
  ValidatorFn,
  AbstractControl,
  ValidationErrors } from '@angular/forms';
import { switchMap } from 'rxjs';
import { QuestionService } from '../services/questionservice';
import { NgFor, NgIf, NgClass } from '@angular/common';

const optionDefaultValue = '';
const noEvaluation = -1;

@Component({
  selector: 'quizzler-singlepick',
  standalone: true,
  imports: [ ReactiveFormsModule, NgFor, NgIf, NgClass ],
  templateUrl: './singlepick.component.html',
  styleUrl: './singlepick.component.css'
})
export class SinglepickComponent implements OnInit {
  private formBuilder = inject(FormBuilder);
  private questionService = inject(QuestionService);

  public questionId = input.required<number>();
  public correctOption = input<number>(noEvaluation);
  public isCorrect = input.required<WritableSignal<boolean>>();
  public selectedOptionId = input.required<WritableSignal<number>>();
  public isSubmitEnabled = output<boolean>();

  public singlePickQuestion = toSignal(
    toObservable(this.questionId).pipe(
      switchMap(id => this.questionService.getSinglePickQuestionById(id))
    )
  );
  public isEvaluated = computed(() => this.correctOption() !== noEvaluation);
 
  public singlePickForm: FormGroup = this.formBuilder.group({
    selectedOption: [optionDefaultValue, [this.anyOptionSelectedValidator()]]
  });

  constructor() {
    effect(
      () => {
        if (this.selectedOptionId()() === this.correctOption()) {
          console.log(`Selected option ${this.selectedOptionId()()} is correct`);
          this.isCorrect().update(() => true);
        }
      },
      { allowSignalWrites: true });
  }

  ngOnInit(): void {
    this.singlePickForm.get('selectedOption')?.valueChanges.subscribe((value) => {
      console.log(`Selected option changed to ${value}`);
      this.selectedOptionId().update(() => Number(value));
    });
    this.singlePickForm.statusChanges.subscribe((status) => {
      this.isSubmitEnabled.emit(status === 'VALID');
    });
  }
    
  private anyOptionSelectedValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      return control.value === optionDefaultValue ? { errNoOptionSelected: true } : null;
    };
  }
}