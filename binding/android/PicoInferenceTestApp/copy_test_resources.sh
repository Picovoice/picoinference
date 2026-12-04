RESOURCE_DIR=../../../resources
ASSET_DIR=./picoinference-test-app/src/androidTest/assets/test_resources

if [ ! -d "${ASSET_DIR}" ]
then
    echo "Creating test audio samples directory..."
    mkdir -p ${ASSET_DIR}
fi

echo "Copying test files..."
cp ${RESOURCE_DIR}/.test/*.pv ${ASSET_DIR}/
