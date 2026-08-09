import { Component, inject, OnInit } from '@angular/core';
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
import { QuestionComponentBase } from '../question/questioncomponent';
import { SinglePickAnswer } from '../entities/questionanswer';

const optionDefaultValue = '';

@Component({
  selector: 'quizzler-singlepick',
  standalone: true,
  imports: [ ReactiveFormsModule, NgFor, NgIf, NgClass ],
  templateUrl: './singlepick.component.html',
  styleUrl: './singlepick.component.css'
})
export class SinglepickComponent extends QuestionComponentBase implements OnInit {
  private formBuilder = inject(FormBuilder);
  private questionService = inject(QuestionService);

  public singlePickQuestion = toSignal(
    toObservable(this.questionId).pipe(
      switchMap(id => this.questionService.getSinglePickQuestionById(id))
    )
  );

  public singlePickForm: FormGroup = this.formBuilder.group({
    selectedOption: [optionDefaultValue, [this.anyOptionSelectedValidator()]]
  });

  ngOnInit(): void {
    this.singlePickForm.get('selectedOption')?.valueChanges.subscribe((value) => {
      this.selectedAnswer().set(new SinglePickAnswer(Number(value)));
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
