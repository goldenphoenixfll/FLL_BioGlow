# Stinknet photo suggestion

This preview model uses public-domain (CC0) iNaturalist photos with research-grade observation labels. The [photo source manifest](stinknet-photo-sources.csv) records the attribution, photo link, and training or holdout assignment for each image. The [Stinknet Stay Away identification guide](https://www.stinknet.org/) informed the choice of lookalikes.

The model uses a frozen ImageNet-pretrained MobileNetV2 encoder and a locally trained binary classification head. It was exported with TensorFlow 2.18.1 to a LiteRT-compatible model with float16 weights. Its input is a center-cropped 160×160 RGB image with float values from 0 to 255. The model normalizes that input internally and outputs one stinknet score. The app uses ≥0.85 for likely stinknet, ≤0.15 for likely another plant, and shows unsure for intermediate scores. These scores are uncalibrated.

There were 230 observations with one photo each. The training split contained 95 stinknet and 69 other-plant photos. The 66 holdout photos came from photographers excluded from training.

| Actual holdout label | Likely stinknet | Likely another plant | Unsure |
| --- | ---: | ---: | ---: |
| Stinknet | 12 | 3 | 5 |
| Other plant | 6 | 19 | 21 |

The other-plant set includes pineapple weed, dogweed, tansy mustard, common groundsel, wild carrot, and brittlebush. The holdout measures performance on a small selected set of public plant photos. Field photos, backgrounds without plants, early growth, and unfamiliar lookalikes need further testing. The app shows the result as a suggestion while leaving the report open for ranger review.
