/-! Finite exact ambiguity example, not a claim about physical light. -/
def observe (x y : Int) : Int × Int := (x, x*x + y*y)

theorem mirror_same_observation : observe 3 4 = observe 3 (-4) := by decide

theorem signed_coordinate_distinguishes : (4 : Int) ≠ -4 := by decide

theorem no_single_exact_inverse_for_both (f : Int × Int → Int) :
    ¬ (f (observe 3 4) = 4 ∧ f (observe 3 (-4)) = -4) := by
  intro h
  have same : f (observe 3 4) = f (observe 3 (-4)) :=
    congrArg f mirror_same_observation
  have contradiction : (4 : Int) = -4 := h.1.symm.trans (same.trans h.2)
  exact signed_coordinate_distinguishes contradiction
