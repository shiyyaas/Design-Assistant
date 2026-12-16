# The runway walk: what it is, how it is judged, and what a camera can see

[Runway library](README.md) · [Walk fundamentals](WALK-01.md) · [Evidence review and rehearsal exercises](WALK-02.md)

These notes distinguish instructor cues from measured movement. The follow-up revisits the runway paper, footwear and arm swing. Historical software thresholds remain provisional.

Sources are marked by kind, because they are not equal:

- **[R]** research, peer reviewed or with a stated method
- **[I]** industry practice, written by coaches, agencies or casting directors
- **[A]** my inference from the above

---

## 1. What a runway walk actually is

### 1.1 The mechanical definition

The walk is not a pose. It is a set of repeatable physical choices.

**Foot placement and hip movement.** Some coaches teach walking along an imaginary line and letting the hips move naturally. Other briefs call for deliberate sway. Watch the landing and the upper body separately. [I, references 15 and 19]

**Stride and head movement.** A long, smooth step is one exercise. Head movement alone cannot establish how the knees, hips or trunk produced it. Footwear and available space affect the result. [A]

**Pace is faster than it appears.** Coaches describe a contradiction: the model
moves at a clip that would feel like a march in daily life while appearing
unhurried. Measured runway speed is quoted at roughly **1.2 to 1.5 m/s**. [I]
For comparison, comfortable adult walking is about **1.2 m/s** (1.18 m/s in men,
1.21 m/s in women in one 20-subject study). [R] The walk is brisk but not
extraordinary; what differs is the *appearance* of calm at that speed.

**Upper body stays quiet.** Shoulders back and down, not pinched; chest open;
spine long; core engaged throughout. The phrase used repeatedly is that the
lower body does the work and the torso must not wobble. [I]

**Arms swing naturally but less than in daily walking**, from the shoulder,
hands relaxed. Two named faults: arms pinned to the sides, and arms swinging
across the body. [I]

**The turn belongs to the choreography.** A continuous turn and a held pose require different timing. See the [paired rehearsal](WALK-01.md). [I]

### 1.2 What "good" means, and why that is contested

There is no single correct walk. The disagreement
between designers is explicit and on the record:

| Brand (reported) | What they ask for |
| --- | --- |
| Marc Jacobs | "the run-for-the-bus walk" |
| Prada | "zombie, sort of straight on", not sexy |
| Balenciaga | "soldier", minimal arm swing |

These are quoted from Supreme's booking team in WWD. [I] A walk that reads as
excellent at one house reads as wrong at another.

**Consequence for the product [A]:** the analyzer must never score a walk
against an abstract ideal. It can only describe how a walk differs from a
reference the user chose, or from the same user on another day. Any absolute
"your walk is 7/10" is unsupportable. This was already the design; the research
confirms it was the right call rather than a shortcut.

### 1.3 The academic picture

A 2024 *Sensors* study classified runway movement from selected video. [R]

Kobayashi, Saito and Murahori took **69 runway videos** from Paris and Milan
spring/summer shows, extracted 13 body landmarks per frame with pose detection,
normalised each walk to one gait cycle (51 frames), applied PCA and
hierarchical clustering, and reconstructed stick figures per cluster.

Findings:

1. The authors selected **five clusters** for this sample.
2. Clusters differ significantly by **year of show** (overall p = 0.013, Cluster 1 versus Cluster 5 p < 0.001).
3. **Exaggerated leg crossing has declined.** Cluster 1, the oldest (early
   2000s to mid-2010s), crossed the legs most; Clusters 4 and 5, the most
   recent, did not cross at all. The medio-lateral ankle distance differed
   significantly between Cluster 1 and Clusters 4 and 5 (F(4,69) = 5.429,
   p < 0.001).
4. One cluster (Cluster 3) walked with a **larger upper-body sway**, and the
   authors attribute this to deliberate attention-seeking rather than error.

The figures reconstruct group patterns. The authors’ explanation of intent is interpretive. The paper did not establish an ideal amount of crossing or a way to infer personal intent. See the [measurement review](WALK-02.md).

The same study is also a warning: they had to manually correct landmarks where
flowing dresses were misread as body parts, and they deliberately excluded
heavy autumn/winter clothing because skeletal detection degrades on it. [R]
That is our problem too, and it is why the analyzer abstains.

---

## 2. Types of walk

Industry sources list overlapping, partly marketing-driven taxonomies. The
useful ones describe *what changes* between styles, not the names.

| Style | Stride | Pace | Hips | Arms | Used for |
| --- | --- | --- | --- | --- | --- |
| Classic catwalk | long, on centre line | moderate | subtle, consequential | slight pendulum | luxury ready-to-wear |
| Power walk | longer, wider | faster | pronounced | strong or rigid | streetwear, avant-garde |
| Editorial | slow, deliberate | slow | minimal | expressive, garment-aware | couture, conceptual |
| Commercial | medium, natural | natural | minimal | natural | high street, retail |
| Theatrical | varied, includes stops | varied | pronounced, on beat | sweeping | high-concept shows |
| Horse walk | high knee lift, feet kicked forward | energetic | strong | controlled | associated with Gisele Bundchen |
| Sashay | moderate | smooth | exaggerated | poised | glamour, body-conscious |
| Menswear | grounded, balanced | controlled | minimal | natural | tailoring, streetwear |

Sources: Skylar Modeling, Masarishop, John Casablancas, Jobwork glossary. [I]
The academic clustering (five clusters) does not map cleanly onto these names,
which suggests the industry taxonomy is partly folklore. [A]

**Turn variants** are also named: the quarter turn, the half turn, the full
turn (a complete circle mid-runway), and the "one and a half" (walk, turn, walk
back toward the front, pose again, turn away). [I]

**Interpretation [A]** Ask which elements should change. A style label alone does not specify the step, gesture or timing.

## 3. How a walk is judged

### 3.1 At a casting

The assessment is short, often under a minute, and covers four things: [I]

1. Can she walk technically, in the shoe she will be given.
2. Does her energy match this collection.
3. Does she take direction when asked for an adjustment.
4. Will she be safe and consistent on a raised runway, under lights, in a fast
   changeover.

Only the first is about technique. Two of the four are about *directability*
and *reliability*, which no video analysis can assess.

### 3.2 The named faults

These are prompts for a coach to check against the brief. [I, references 13, 17 and 19]

- Where did the gaze change and was it intentional?
- Did the arms, shoulders or hands change at the same point on another pass?
- Did the walker arrive on the cue and leave at the intended time?
- Was the change in hip movement or head height requested?

A visible movement cannot establish anxiety, disengaged muscles or lack of confidence. [A]

### 3.3 A published grading formula

One prior system is *CatwalkGrader* (Dong and
Sun, 2021), a MediaPipe-based mobile app. [R] It grades from a front-view video
with three components and these weights:

| Component | Weight (formula 1) | Weight (formula 2) |
| --- | --- | --- |
| Shoulders | 35% | 30% |
| Arms | 30% | 25% |
| Feet | 35% | 45% |

They chose formula 1 because it scored more accurately against their own
standards, using 30 "great", 20 "good" and 5 "bad" walks per component. They
also note two limitations we share: a front view cannot capture everything, and
the system only suits "the most common" catwalk style.

**This is the direct prior art for our project and must be cited and
differentiated.** Their approach grades against an absolute standard. Ours
aligns against a reference. Given section 1.2, the reference approach is the
more defensible one, but that is a claim we have to argue, not assume.

The 35/30/35 weighting is not validated beyond three sample videos. It is a
starting point for discussion, not a fact.

---

## 4. Normal walking, in numbers

These adult walking measurements provide context. They were collected under different conditions from runway rehearsals. [R]

| Measure | Typical value | Source |
| --- | --- | --- |
| Cadence | 90–120 steps/min | NPTE / Musculoskeletal Key |
| Cadence, measured | 107.6 +/- 4.3 (men), 114.5 +/- 7.6 (women) | Chung et al. 2010 |
| Walking speed | ~1.18-1.21 m/s | Chung et al. 2010 |
| Stride length | 1.31 m (men), 1.26 m (women) | Chung et al. 2010 |
| Pelvic rotation (transverse) | 10 +/- 3.5 degrees total | Murray et al. 1964 |
| Thoracic rotation | 6.9 +/- 1.9 degrees, opposite to pelvis | Murray et al. 1964 |
| Trunk rotation, global frame | 6.9 +/- 2.9 degrees range | Chung et al. 2010 |
| Trunk obliquity, global frame | **3.3 +/- 1.4 degrees range** | Chung et al. 2010 |
| Lateral head sway | 6.0 +/- 1.7 cm | Murray et al. 1964 |
| Vertical oscillation | 4.9 +/- 1.1 cm | Murray et al. 1964 |

The obliquity value describes a range over a gait cycle. A difference between two video frames is a different quantity. The same issue applies to head movement in centimetres and shoulder displacement in a normalised image. None of these values supplies an error threshold. [A]

## 5. What heels do

Studies of footwear use different speeds, shoes and outcomes. Their results include the following observations.

- Stride length and walking speed fall significantly; foot clearance falls;
  toe-out angle increases. Effect size for stride length: Cohen's d = -1.09. [R]
- Knee flexion at heel strike increases (5.4 degrees vs 2.1 degrees). [R]
- Spine rotation becomes "more severe" and pelvis, trunk and head show
  "outstanding fluctuations in the vertical direction". [R]
- Stride length follows an inverted U with heel height: peaks around 8 cm
  (+8.9% vs barefoot) and declines at 12 cm. [R]
- Pelvic obliquity symmetry is disrupted mainly at extreme heel height (12 cm),
  not at 8 cm. [R]
- One older study found **no** significant heel effect on pelvis and trunk
  motion in the frontal and transverse planes. [R]

An unchanged frontal-plane angle can coexist with a shorter stride or altered vertical excursion. Compare equivalent outcomes and conditions before treating findings as contradictory. Record shoe changes when comparing passes. [A]

## 6. Music, tempo and pacing

- Typical runway music is **108-140 BPM**, with **110-125** the commonly quoted
  band. [I][R]
- Models do not strictly walk to the beat: a NYFW music director says the music
  is about mood, not synchronisation. [I] A show DJ says the opposite, that
  models walk to the beat whether they mean to or not, which is why tempo is
  held constant per section. [I]
- Shows are fast: one director describes "girls every eight seconds" and
  anything past 12 minutes feeling long. [I]
- Tempo is tuned to the garment: heavier fabrics want slower beats so the drape
  reads. [R]

**Consequence for the product [A]:** cadence is partly imposed by the
soundtrack, so a fast cadence is not automatically a fault. Our analyzer does
not use audio, which is fine, but it must not treat cadence as a quality signal
in isolation.

---

## 7. What the camera can and cannot see

This is the section that should drive the feature set.

### Distinguish the movement from the image

| Observation | What remains uncertain |
|---|---|
| Apparent gap between ankles | Which foot landed across the path, ground distance and toe direction |
| Time between visible contacts | Cadence if contacts are hidden or misidentified |
| Sideways torso displacement | Camera roll, depth and the cause of movement |
| Relative shoulder and hip slopes | Rotation about the vertical axis |
| Wrist height difference | Forward and backward reach or effort |
| Ear line relative to shoulders | Chin pitch and gaze |
| Timing of a change of facing | Whether the turn met the brief |

The [feature definitions](../../../backend/app/runway/features.py) use projected landmarks. The field called `stride` is ankle separation in an image divided by shoulder width. It does not measure the distance travelled between successive contacts of the same foot. The field called `crossing` uses absolute horizontal separation. Its fifth percentile can include passing feet. See [Study 02](WALK-02.md) for the difference from contact-based measurements.

## 8. What this changes in the product

1. Compare similar passes against the intended action. Avoid an overall quality grade.
2. Review turns separately from steady walking.
3. Record constraints that matter to the rehearsal, including footwear and occupied hands.
4. Keep uncertain events unlabelled. A missed observation is different from a successful pass.
5. Treat published adult gait values as background until instructors validate the specific coaching outcome.

## 9. Garments on the walk

Every source treats the garment as a constraint on the walk, not decoration.

**Long gowns and trains.** The stride slows and becomes deliberate. Coaches
teach a small forward kick with each step to send fabric ahead of the foot
rather than under it. The turn is where trains cause problems: the train must
sweep around rather than wrap. Some models learn an almost invisible kick to
clear it. Holding the gown slightly above the floor is the fallback. [I]

**Bulky and heavy garments.** Coats and structured jackets shift the balance
point. Shoulders must stay back and down *against* the pull of the weight, and
arm swing usually shrinks to avoid catching on sleeves or trim. [I]

**Asymmetry.** Asymmetric hems and dramatic sleeves require awareness beyond
the standard walk. [I]

**Accessories.** A rigid bag restricts arm swing. Sunglasses reduce peripheral
vision. Both change the walk measurably. [I]

**Heavy clothing and pose detection.** The *Sensors* study excluded autumn and
winter collections because heavy clothing makes skeletal detection less
accurate, and had to hand-correct landmarks where flowing dresses were misread
as limbs. [R]

**Consequence for the product [A]:** garment class is not a cosmetic tag. A
coat legitimately reduces arm swing and a gown legitimately shortens stride. If
the analyzer does not know what the model is wearing, it will report correct
adaptation as error. Either the user declares the garment class, or the
analyzer must abstain on arm-swing and stride judgements.



## 10. Men and women: is the walk different?

Short answer: the measured difference is smaller than the perceived one, the
runway convention is the largest real difference, and that convention is
currently dissolving.

### 10.1 What the biomechanics says

| Measure | Difference | Source |
| --- | --- | --- |
| Pelvic obliquity, frontal plane | women greater, ~1.9 degrees mean | Lewis et al.; Bruening 2015 |
| Pelvis rotation, transverse | women greater; 17.3 vs 11.9 degrees at 1.75 m/s | Whitcome et al. 2017 |
| Torso rotation, transverse | women greater | Bruening 2015, 2020 |
| Arm swing | women greater | Bruening et al. 2015 |
| Torso sway | women **less** | Bruening et al. 2015 |
| Stride length | men longer in absolute terms | Bruening 2015; Ko 2011 |
| Cadence | women higher | Ko 2011; Bruening 2015 |
| Ankle range of motion | women greater | Ko et al. 2011 |
| Hip range of motion, sagittal | men greater | Ko et al. 2011 |
| Stride width | women narrower | Ko et al. 2011 |

One caveat changes how all of this should be read. When step length and cadence
are **normalised for body size**, the spatiotemporal differences disappear
(Bruening et al. 2020, 48 adults at controlled non-dimensional speeds). Stride
and cadence differences between men and women are mostly *size*, not sex.

What survives normalisation is joint motion: frontal-plane pelvis, sagittal
ankle, and transverse pelvis and torso ranges. Those the authors describe as
"more inherent". A 2014 meta-analysis is blunter still: in modern kinematic
studies, sex differences are "surprisingly limited, contradictory, or
equivocal". [R]

### 10.2 What perception says

Observers identify a walker's sex from point-light displays at **57% to 75%**
accuracy against a 50% chance baseline. Kozlowski and Cutting (1977) got 63%.
A 2023 study got 63% from cloud-like stills, 70% from skeleton stills and 73%
from movies. [R]

The important result for us is the 2023 one: **motion added almost nothing over
form in a frontal view.** Shoulder width did most of the work. The earlier
finding that "male" is perceived when shoulder movement exceeds hip movement
(Cutting 1978) describes a real cue, but the modern replication suggests it is
secondary to silhouette. [R]

So the "gendered walk" people think they see is substantially a gendered
*silhouette*. That matters here, because our features divide by shoulder width,
which removes a large part of exactly the signal human observers rely on.

### 10.3 What the runway actually does

The industry convention is explicit and is the biggest real difference:

- **Women's catwalk: "X" formation.** One foot placed in front of the other,
  along the centre line. The hip movement follows from it.
- **Men's catwalk: "V" formation.** Feet kept apart with the toes turned
  slightly outward, deliberately *not* crossing. Less hip movement, more width
  across the upper body.

Sources: wikiHow's male runway guide, MenStyleFashion, LiveAbout, Center Stage,
NGM Modeling. [I]

Two qualifications. First, the industry advice contradicts itself: one of those
same guides, in the same article that describes the V, tells men to "place each
foot in front of the other". Second, the distinction is eroding. Kobayashi et
al.'s Cluster 5, the most recent, walks "with a normal gait, not completely
crossing their legs", and the authors connect it to the gender-fluidity turn in
fashion from the mid-2010s. [R] Co-ed casting is now ordinary: Burberry's first
co-ed show in 2016, Margiela's in 2019, Versace showing equal numbers of men and
women in 2020, and women walking "menswear" looks at Paris men's week. [I]

### 10.4 What this means for coaching

Describe foot direction, lane width and crossing separately. A narrow stance can have turned-out toes. A single absolute gap cannot distinguish the examples in section 10.3. Ask about the requested movement and avoid assigning technique by gender. [A]

## 11. Open questions

Things this research did not settle, and which the project should either test
or declare:

1. **How much leg crossing is current?** Kobayashi et al. show it declined, but
   give no current target value. Measuring our reference clips would produce a
   number the literature lacks.
2. **Is the 35/30/35 weighting defensible?** CatwalkGrader validated it on three
   videos. We could test it on ours, or decline to weight at all.
3. **Does front-view analysis agree with side-view?** Both sources flag that the
   two views differ substantially. We have only ever tested front-ish views.
4. **What is the inter-rater agreement on "bad arm swing"?** Unknown in the
   literature. Our annotation exercise would produce it.
5. **Do heels or garment class dominate the measured differences?** Testable by
   comparing the same model under the same conditions with only the shoes
   changed.
6. **Can reviewers distinguish crossover from narrow placement?** Check the same contacts against a marked path and record uncertain observations separately.

[Study 02](WALK-02.md) follows up on questions 1, 4, 5 and 6. Instructor agreement remains unmeasured.

---

## References

Research:

1. Kobayashi Y., Saito S., Murahori T. (2024). *Classification of Fashion
   Models' Walking Styles Using Publicly Available Data, Pose Detection
   Technology, and Multivariate Analysis.* Sensors 24(12):3865.
   https://www.mdpi.com/1424-8220/24/12/3865
2. Dong T., Sun Y. (2021). *CatwalkGrader: A Catwalk Analysis and Correction
   System using Machine Learning and Computer Vision.* MLAIJ 8(3).
   https://aircconline.com/mlaij/V8N3/8321mlaij03.pdf
3. Chung C.Y. et al. (2010). *Kinematic aspects of trunk motion and gender
   effect in normal adults.* J NeuroEng Rehabil 7:9.
   https://pmc.ncbi.nlm.nih.gov/articles/PMC2843703/
4. Murray M.P., Kory R.C. et al. (1964). *Walking Patterns of Normal Men.*
   J Bone Joint Surg Am.
   https://orthopedicindex.com/library/murray-1964-walking-patterns-of-normal-men
5. Opila-Correia K.A. (1990). *Kinematics of high-heeled gait.*
   https://pubmed.ncbi.nlm.nih.gov/2327881
6. Park S., Lee M., Park J. (2013). *The Relationship among Stride Parameters,
   Joint Angles, and Trajectories of the Body Parts during High-Heeled Walking.*
   J Ergon Soc Korea 32(3):245. https://doi.org/10.5143/jesk.2013.32.3.245
7. Tanigawa K. et al. (2025). *The effects of high-heeled shoes on gait
   parameters in healthy adult women.* PLOS One.
   https://journals.plos.org/plosone/article?id=10.1371/journal.pone.0327250
8. Totorean A.-D. et al. (2026). *Footwear Heel Height and Gait Biomechanics in
   Healthy Young Women.* https://pmc.ncbi.nlm.nih.gov/articles/PMC13300841/
9. Tanabe H., Yamamoto K. (2023). *Structural equation modeling of female gait
   attractiveness using gait kinematics* (includes seven professional runway
   models). https://pmc.ncbi.nlm.nih.gov/articles/PMC10587354/
10. Bonnefoy A., Armand S. *Normal Gait.*
    https://archive-ouverte.unige.ch/unige:81179
11. Musculoskeletal Key, gait and posture analysis (cadence norms).
    https://musculoskeletalkey.com/gait-and-posture-analysis/

Industry:

12. Online Model Academy, *How Do Models Walk in Runway Shows? A Pro Guide.*
    https://www.onlinemodelacademy.com/blog/how-do-models-walk-in-runway-shows/
13. WWD, *Walk This Way: A Runway Lesson* (Supreme bookers, NY Models coach).
    https://wwd.com/fashion-news/fashion-features/feature/walk-this-way-6214580-570813/
14. Skylar Modeling, *Ramp Walk, Catwalk and Runway Walk Guide.*
    https://skylarmodeling.com/model-blog/the-ultimate-guide-to-ramp-walk-catwalk-and-runway-walk-styles-techniques-and-tips/
15. John Casablancas, *Working the Runway* (walk and turn variants).
    https://www.jcasablancas.com/working-the-runway/
16. Masarishop, *Mastering 8 Different Types of Runway Walks.*
    https://www.masarishop.com/newsroom/fashion-style/types-of-runway-walks-and-how-to-master-them.html
17. TIME, *How to Walk Like a Model in Four Easy Steps* (Natalie Joos).
    https://time.com/archive/7223605/how-to-walk-like-a-model-in-four-easy-steps-qa-with-casting-director-natalie-joos/
18. ANT Management, *Six Runway Training Basics* (garment-specific adjustments).
    https://antmgmt.com/qatar/blog/runway-training-basics
19. MasterClass, *Naomi Campbell's Runway Walk Tips.*
    https://www.masterclass.com/articles/runway-walk
20. CM Models, *Runway Tips* (speed 1.2-1.5 m/s, 110-130 BPM).
    https://cmmodels.com/modenschau-laufsteg-catwalk-tipps-models/
21. Shakespeare Music, fashion show music FAQ (110-125 BPM).
    https://www.shakespearemusic.com/industries/fashion-shows
22. Billboard, *The Science Behind NYFW's Runway Music.*
    https://www.billboard.com/music/music-news/nyfw-music-director-interview-7965672/
23. Jovani, *Walking in a Pageant Gown with a Train.*
    https://www.jovani.com/blog/design-trends/pageant-gown-walking-practice/

Sex differences:

24. Bruening D.A., Frimenko R.E., Goodyear C., Bowden D.R., Fullenkamp A.M.
    (2015). *Sex differences in whole body gait kinematics at preferred speeds.*
    Gait & Posture. https://doi.org/10.1016/j.gaitpost.2014.12.011
25. Bruening D.A., Baird A.R., Weaver K.J., Rasmussen A.T. (2020). *Whole body
    kinematic sex differences persist across non-dimensional gait speeds.*
    https://pmc.ncbi.nlm.nih.gov/articles/PMC7440644/
26. Ko S., Tolea M.I., Hausdorff J.M., Ferrucci L. (2011). *Sex-specific
    differences in gait patterns of healthy older adults.*
    https://pmc.ncbi.nlm.nih.gov/articles/PMC3124580/
27. Whitcome K.K., Miller E.E., Burns J.L. (2017). *Pelvic Rotation Effect on
    Human Stride Length.* The Anatomical Record 300:752-763.
    https://anatomypubs.onlinelibrary.wiley.com/doi/10.1002/ar.23551
28. Lewis C.L., Laudicina N.M., Khuu A., Loverro K.L. *The Human Pelvis:
    Variation in structure and function during gait.*
    https://pmc.ncbi.nlm.nih.gov/articles/PMC5545133/
29. Frimenko R.E., Whitehead C., Bruening D.A. (2014). *Do Men and Women Walk
    Differently? A Review and Meta-Analysis of Sex Difference in Non-Pathological
    Gait Kinematics.* https://doi.org/10.21236/ada597428
30. Bobbert M.F., Lemmens M.V., Groeneveld M.J. (2023). *Motion information
    plays only a secondary role in sex identification of walking persons in
    frontal view.* https://pmc.ncbi.nlm.nih.gov/articles/PMC9970005/
31. Kozlowski L.T., Cutting J.E. (1977). *Recognizing the sex of a walker from a
    dynamic point-light display.* https://doi.org/10.3758/bf03198740
32. Cutting J.E., Proffitt D.R., Kozlowski L.T. (1978). *Generation of Synthetic
    Male and Female Walkers through Manipulation of a Biomechanical Invariant.*
    https://journals.sagepub.com/doi/10.1068/p070393
33. Asanoi C., Oda K. (2022). *Important feature identification for perceptual sex
    of point-light walkers using supervised machine learning.*
    https://pmc.ncbi.nlm.nih.gov/articles/PMC9652711/

Men's walk and co-ed casting:

34. wikiHow, *3 Ways to Walk the Runway for Male Models.*
    https://www.wikihow.com/Walk-the-Runway-for-Male-Models
35. MenStyleFashion, *Walk the Walk: Guide to Male Catwalk Choreography.*
    https://menstylefashion.com/walk-walk-step-step-guide-male-catwalk-choreography/
36. LiveAbout, *Learn How to Become a Male Runway Model.*
    https://www.liveabout.com/how-to-become-a-male-runway-model-2379357
37. Center Stage, *How To Walk Like A Model.*
    https://centerstage.co.uk/2021/10/15/walk-like-a-model/
38. NGM Modeling, *Male Model Ramp Walk Tutorial.*
    https://www.ngmmodeling.com/male-model-ramp-walk-tutorial/
39. Dazed, *Why genderless casting is fashion's next frontier.*
    https://www.dazeddigital.com/fashion/article/43141/1/genderless-casting-nonbinary-trans-models-louis-vuitton-krow-jay-espinosa
40. The Guardian, *Versace steers its trademark glamour beyond gender.*
    https://theguardian.com/fashion/2020/feb/21/versace-steers-its-trademark-glamour-beyond-gender
41. Vogue, *Burberry's Cool Androgyny for the Runway.*
    https://www.vogue.com/article/burberry-fall-2016-runway-show-casting-models-mens-womens-androgyny-virginia-woolf-orlando
42. AP News, *Gender blur shines at Paris men's fashion week.*
    https://apnews.com/article/fashion-gender-bending-paris-week-men-nonbinary-abcd1317b357b062e9e4eb1195ed703f
